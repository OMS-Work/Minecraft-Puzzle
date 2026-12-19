/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
 * WIP / experimental: this project is incomplete; do not use for daily play.
 */
package dev.puzzle.boot.plan;

import dev.puzzle.adapter.AdapterContext;
import dev.puzzle.adapter.ModDescriptor;

import java.io.IOException;
import java.net.URL;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Assembles the game class loader inputs: the URL list, the child-first ("local") class set, and the extracted nested jars. Mirrors the original inlined logic in {@code Bootstrap.main} exactly. */
public final class ClasspathBuilder {

    private ClasspathBuilder() {
    }

    public static Classpath build(Path gameJar, Path modsDir, Path gameDir,
                                  List<ModDescriptor> mods, List<Path> mergedJars,
                                  AdapterContext context) throws IOException {
        Set<String> localClasses = new HashSet<>(index(gameJar));
        List<URL> urls = new ArrayList<>();
        urls.add(gameJar.toUri().toURL());
        // Version libraries (DFU, guava, ...) must share the game loader with mods; otherwise mixin interfaces cannot be implemented on library classes.
        String classPath = System.getProperty("java.class.path", "");
        for (String entry : classPath.split(java.io.File.pathSeparator)) {
            if (entry.isBlank()) {
                continue;
            }
            Path library = Path.of(entry);
            if (!java.nio.file.Files.isRegularFile(library)) {
                continue;
            }
            String fileName = library.getFileName().toString();
            if (fileName.contains("sponge-mixin") || fileName.startsWith("puzzle")) {
                continue;
            }
            // Only pull in libraries that must share the game loader (DFU + serialization).
            if (!fileName.contains("datafixerupper")) {
                continue;
            }
            try {
                urls.add(library.toUri().toURL());
                localClasses.addAll(index(library));
            } catch (Throwable ignored) {
            }
        }
        // Fabric API shims are loaded by this loader so they can resolve Minecraft types.
        urls.add(ClasspathBuilder.class.getProtectionDomain().getCodeSource().getLocation());
        for (ModDescriptor mod : mods) {
            urls.add(mod.jar().toUri().toURL());
            for (String name : index(mod.jar())) {
                if (shouldExpose(name)) {
                    localClasses.add(name);
                }
            }
        }
        // Platform variants that lost de-duplication: only their classes are exposed, so a Fabric-selected library can still satisfy NeoForge-only call sites.
        for (Path merged : mergedJars) {
            try {
                urls.add(merged.toUri().toURL());
                localClasses.addAll(index(merged));
            } catch (Throwable failure) {
                System.out.println("[Puzzle] could not merge " + merged.getFileName() + ": " + failure);
            }
        }

        // Jar-in-jar: nested libraries must be on the classpath too.
        List<Path> nested = new ArrayList<>();
        Set<String> nestedSeen = new HashSet<>();
        Path jijCache = gameDir.resolve(".puzzle").resolve("jij");
        for (ModDescriptor mod : mods) {
            NestedJarExtractor.extract(mod.jar(), jijCache, nested, nestedSeen, 0, context);
        }
        // Plain library jars dropped into mods/ (no mod metadata) are put on the class path as-is.
        try (var paths = java.nio.file.Files.walk(modsDir)) {
            for (Path jar : paths.filter(dev.puzzle.adapter.ModFiles::isModArchive).toList()) {
                if (isModJar(jar) || nestedSeen.contains(hashOf(jar))) {
                    continue;
                }
                urls.add(jar.toUri().toURL());
                for (String name : index(jar)) {
                    if (shouldExpose(name)) {
                        localClasses.add(name);
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        // Bundles without root metadata (e.g. KotlinForForge "*-all.jar") still carry jarjar deps.
        final List<Path> nestedList = nested;
        try (var paths = java.nio.file.Files.walk(modsDir)) {
            paths.filter(dev.puzzle.adapter.ModFiles::isModArchive)
                    .forEach(jar -> NestedJarExtractor.extract(jar, jijCache, nestedList, nestedSeen, 0,
                            context));
        } catch (Throwable ignored) {
        }
        // Fabric API modules are often bundled by several mods at different versions; keeping all of them duplicates mixin accessors. Keep only the newest version of each fabric-* module.
        nested = LibraryDeduper.dedup(nested, mods);
        for (int i = 0; i < nested.size(); i++) {
            nested.set(i, dev.puzzle.plus.PuzzlePlus.translateNested(nested.get(i), context));
        }
        for (Path jar : nested) {
            urls.add(jar.toUri().toURL());
            for (String name : index(jar)) {
                if (shouldExpose(name)) {
                    localClasses.add(name);
                }
            }
        }
        if (!nested.isEmpty()) {
            System.out.println("[Puzzle] extracted " + nested.size() + " nested jar(s)");
        }
        return new Classpath(urls, localClasses, nested);
    }

    /** Classes that must stay in the parent loader (or be supplied by a permissive shim) are excluded from the child-first set. */
    private static boolean shouldExpose(String name) {
        // MixinExtras must stay in the parent loader: a child copy breaks sugar LocalRef.
        if (name.startsWith("com.llamalad7.mixinextras")) {
            return false;
        }
        if (name.equals("net.fabricmc.fabric.impl.registry.sync.ListenableRegistry")) {
            return false; // parent shim supplies a no-op implementation
        }
        if (name.startsWith("net.fabricmc.fabric.api.networking.")
                || name.startsWith("net.fabricmc.fabric.impl.networking.")) {
            return false; // permissive shim avoids module-side payload type validation
        }
        if (name.startsWith("net.neoforged.neoforge.common.ModConfigSpec")) {
            return false; // shim carries the newer API surface
        }
        if (name.equals("net.fabricmc.fabric.api.command.v2.ArgumentTypeRegistry")) {
            return false; // shim avoids the module's untransformed accessor stub
        }
        // Fabric loader API + entrypoint interfaces must stay parent-first: Puzzle's own shim classes (dev.puzzle.shim.FabricLoaderShim, dev.puzzle.boot.ModLoaderImpl) implement / check them in the app…
        if (name.startsWith("net.fabricmc.loader.") || name.startsWith("net.fabricmc.api.")) {
            return false;
        }
        return true;
    }

    /** True when a jar declares Fabric/Forge/NeoForge mod metadata. */
    private static boolean isModJar(Path jar) {
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            return zip.getEntry("META-INF/puzzle.mod.json") != null
                    || zip.getEntry("fabric.mod.json") != null
                    || zip.getEntry("META-INF/neoforge.mods.toml") != null
                    || zip.getEntry("META-INF/mods.toml") != null;
        } catch (Throwable failure) {
            return true;
        }
    }

    private static String hashOf(Path jar) {
        try {
            return java.util.HexFormat.of().formatHex(
                    java.security.MessageDigest.getInstance("SHA-256")
                            .digest(java.nio.file.Files.readAllBytes(jar)));
        } catch (Throwable failure) {
            return "";
        }
    }

    private static Set<String> index(Path jar) throws IOException {
        Set<String> classes = new HashSet<>(1 << 13);
        if (!java.nio.file.Files.isRegularFile(jar) || java.nio.file.Files.size(jar) == 0L) {
            System.out.println("[Puzzle] skipping empty jar " + jar);
            return classes;
        }
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            var entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                String name = entry.getName();
                if (name.endsWith(".class") && !name.contains("META-INF/")) {
                    classes.add(name.substring(0, name.length() - 6).replace('/', '.'));
                }
            }
        }
        return classes;
    }
}
