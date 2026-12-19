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
package dev.puzzle.adapter;

import dev.puzzle.adapter.fabric.FabricAdapter;
import dev.puzzle.adapter.forge.ForgeAdapter;
import dev.puzzle.adapter.neoforge.NeoForgeAdapter;
import dev.puzzle.adapter.nativeformat.NativeAdapter;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.zip.ZipFile;

/** Tries every adapter for every jar, then recurses into Fabric's nested jars ({@code META-INF/jars/*.jar}, "jar-in-jar"). */
public final class AdapterRegistry {

    private static final int MAX_NESTING = 2;

    private final List<ModAdapter> adapters = List.of(
            new NativeAdapter(),
            new FabricAdapter(),
            new NeoForgeAdapter(),
            new ForgeAdapter());

    /**
     * Publish every adapter's kernel-facing {@link dev.puzzle.kernel.spi.PlatformAdapter} view so
     * the kernel can query registry timing / pipeline stages without importing adapter/platform types.
     */
    static {
        for (ModAdapter adapter : List.<ModAdapter>of(
                new NativeAdapter(), new FabricAdapter(), new NeoForgeAdapter(), new ForgeAdapter())) {
            if (adapter instanceof dev.puzzle.kernel.spi.PlatformAdapter platform) {
                dev.puzzle.kernel.spi.PlatformAdapters.register(platform);
            }
        }
    }

    public record Outcome(List<ModDescriptor> mods, List<String> notes, List<Path> mergedJars) {
    }

    public Outcome discover(Path modsDir, AdapterContext context) throws IOException {
        List<Path> jars = new ArrayList<>();
        if (Files.isDirectory(modsDir)) {
            try (var stream = Files.list(modsDir)) {
                stream.filter(ModFiles::isModArchive).sorted().forEach(jars::add);
            }
        }
        if (jars.isEmpty()) {
            return new Outcome(List.of(), List.of(), List.of());
        }

        List<String> notes = java.util.Collections.synchronizedList(new ArrayList<>());
        List<Future<List<ModDescriptor>>> futures = new ArrayList<>();
        int threads = Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors() - 1));
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            for (Path jar : jars) {
                futures.add(pool.submit(() -> readJar(jar, context, notes, 0)));
            }
            List<ModDescriptor> all = new ArrayList<>();
            for (Future<List<ModDescriptor>> future : futures) {
                all.addAll(future.get());
            }
            ModResolver.Resolution resolution = ModResolver.resolve(all);
            notes.addAll(resolution.notes());
            return new Outcome(resolution.mods(), notes, resolution.mergedJars());
        } catch (Exception e) {
            throw new IOException("mod discovery failed", e);
        } finally {
            pool.shutdownNow();
        }
    }

    private List<ModDescriptor> readJar(Path jar, AdapterContext context, List<String> notes, int depth) {
        for (ModAdapter adapter : adapters) {
            try {
                if (!adapter.matches(jar)) {
                    continue;
                }
                ModDescriptor descriptor = adapter.read(jar, context);
                if (descriptor == null) {
                    continue;
                }
                List<ModDescriptor> result = new ArrayList<>();
                result.add(descriptor);
                if (depth < MAX_NESTING) {
                    result.addAll(readNested(jar, context, notes, depth + 1));
                }
                return result;
            } catch (UnsupportedPlatformException e) {
                notes.add(jar.getFileName() + " [" + adapter.platform().id() + "] skipped: " + e.getMessage());
                return List.of();
            } catch (Throwable t) {
                notes.add(jar.getFileName() + " [" + adapter.platform().id() + "] failed: " + t);
                if (Boolean.getBoolean("puzzle.debug.adapter")) {
                    t.printStackTrace(System.out);
                }
                return List.of();
            }
        }
        notes.add(jar.getFileName() + " is not a Puzzle-compatible mod (no adapter matched)");
        return List.of();
    }

    /** Nested jars are real mods and must be discovered recursively: Fabric jar-in-jar bundles ({@code META-INF/jars/}) and NeoForge jarjar bundles ({@code META-INF/jarjar/}). */
    private List<ModDescriptor> readNested(Path jar, AdapterContext context, List<String> notes, int depth) {
        List<ModDescriptor> nested = new ArrayList<>();
        Path dir = context.cacheDir().resolve("nested").resolve(shortHash(jar));
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            var entries = zip.entries();
            while (entries.hasMoreElements()) {
                var entry = entries.nextElement();
                String name = entry.getName();
                boolean neoforgeJarJar = name.startsWith("META-INF/jarjar/");
                if ((!neoforgeJarJar && !name.startsWith("META-INF/jars/")) || !name.endsWith(".jar")) {
                    continue;
                }
                Path target = dir.resolve(Path.of(name).getFileName().toString());
                if (!Files.isRegularFile(target)) {
                    Files.createDirectories(dir);
                    Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
                    try (InputStream in = zip.getInputStream(entry)) {
                        Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
                    }
                    Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
                }
                if (neoforgeJarJar && !hasModMetadata(target)) {
                    continue;
                }
                nested.addAll(readJar(target, context, notes, depth));
            }
        } catch (Throwable t) {
            notes.add("could not read nested jars of " + jar.getFileName() + ": " + t);
        }
        return nested;
    }

    /** True when a nested jar declares a mod (NeoForge/Forge/Fabric/Quilt), not just a library. */
    private static boolean hasModMetadata(Path jar) {
        try (ZipFile nested = new ZipFile(jar.toFile())) {
            return nested.getEntry("META-INF/neoforge.mods.toml") != null
                    || nested.getEntry("META-INF/mods.toml") != null
                    || nested.getEntry("fabric.mod.json") != null
                    || nested.getEntry("quilt.mod.json") != null;
        } catch (Exception e) {
            return false;
        }
    }

    private static String shortHash(Path jar) {
        try {
            long size = Files.size(jar);
            long modified = Files.getLastModifiedTime(jar).toMillis();
            return Long.toHexString((jar.toString() + ':' + size + ':' + modified).hashCode() & 0xffffffffL);
        } catch (IOException e) {
            return Integer.toHexString(jar.toString().hashCode());
        }
    }
}
