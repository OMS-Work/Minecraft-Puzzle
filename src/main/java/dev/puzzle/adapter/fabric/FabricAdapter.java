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
package dev.puzzle.adapter.fabric;

import dev.puzzle.adapter.AdapterContext;
import dev.puzzle.adapter.ModAdapter;
import dev.puzzle.adapter.ModDescriptor;
import dev.puzzle.adapter.Platform;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipFile;

/** Loads Fabric mods: remap intermediary -> Mojmap, then hand the jar to the shared loader core. */
public final class FabricAdapter implements ModAdapter, dev.puzzle.kernel.spi.PlatformAdapter {

    @Override
    public String id() {
        return Platform.FABRIC.id();
    }

    @Override
    public dev.puzzle.kernel.spi.RegistryMode registryMode() {
        // Fabric registers immediately inside entrypoints while the registration window is open.
        return dev.puzzle.kernel.spi.RegistryMode.EAGER;
    }

    @Override
    public Platform platform() {
        return Platform.FABRIC;
    }

    /** A translated 1.20.1 mixin config is only auto-enabled when none of its classes injects callbacks: those handlers encode the old method layout and break verification. */
    private static boolean isSafeTranslatedConfig(Path jar, String config) {
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(jar.toFile())) {
            String entryName = null;
            var entries = zip.entries();
            while (entries.hasMoreElements()) {
                var entry = entries.nextElement();
                if (entry.getName().endsWith(config.replace('\\', '/'))) {
                    entryName = entry.getName();
                    break;
                }
            }
            if (entryName == null) {
                return false;
            }
            String text = new String(zip.getInputStream(zip.getEntry(entryName)).readAllBytes(),
                    java.nio.charset.StandardCharsets.UTF_8);
            com.google.gson.JsonObject json = com.google.gson.JsonParser.parseString(text).getAsJsonObject();
            String pkg = json.has("package") ? json.get("package").getAsString() : "";
            for (String group : new String[]{"mixins", "client", "server"}) {
                if (!json.has(group)) {
                    continue;
                }
                for (var element : json.getAsJsonArray(group)) {
                    String className = pkg.isEmpty() ? element.getAsString()
                            : pkg + "." + element.getAsString();
                    String classEntry = className.replace('.', '/') + ".class";
                    var bytes = zip.getEntry(classEntry);
                    if (bytes == null) {
                        continue;
                    }
                    byte[] data = zip.getInputStream(bytes).readAllBytes();
                    String pool = new String(data, java.nio.charset.StandardCharsets.ISO_8859_1);
                    if (pool.contains("Lorg/spongepowered/asm/mixin/injection/Inject;")
                            || pool.contains("Lorg/spongepowered/asm/mixin/injection/ModifyVariable;")) {
                        return false;
                    }
                }
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    @Override
    public boolean matches(Path jar) {
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            return zip.getEntry(FabricMeta.METADATA) != null;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public ModDescriptor read(Path jar, AdapterContext context) throws Exception {
        FabricMeta meta = FabricMeta.read(jar);
        // Fabric API is a platform library: its mixins target Fabric Loader internals and 1.20.x classes, so loading a modpack copy into a 1.21.1 runtime breaks PlayerList verification.
        String id = meta.id() == null ? "" : meta.id();
        String file = jar.getFileName().toString();
        if (id.equals("fabric-api") || id.equals("fabric") 
                || file.startsWith("fabric-api-") || file.startsWith("fabric-loader-")) {
            return null;
        }
        Path prepared = dev.puzzle.plus.PuzzlePlus.translate(jar, context, meta.depends().get("minecraft"));
        if (prepared == jar) {
            prepared = FabricRemapper.ensure(jar, context);
        }

        List<String> warnings = new ArrayList<>();
        if (meta.accessWidener() != null) {
            boolean found = false;
            try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(jar.toFile())) {
                var entry = zip.getEntry(meta.accessWidener());
                if (entry != null) {
                    found = true;
                    dev.puzzle.aw.AccessWidener.register(
                            new String(zip.getInputStream(entry).readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
                }
            } catch (Throwable ignored) {
            }
            if (!found) {
                warnings.add("access widener file missing: " + meta.accessWidener());
            }
        }
        String side = System.getProperty("puzzle.side", "server");
        var entrypoints = meta.entrypoints();
        var mixins = meta.mixins();
        boolean clientOnly = "client".equals(meta.environment());
        boolean serverOnly = "server".equals(meta.environment());
        if ((clientOnly && !"client".equals(side)) || (serverOnly && "client".equals(side))) {
            entrypoints = java.util.Map.of();
            mixins = java.util.List.of();
            warnings.add("environment " + meta.environment() + " -> skipped on " + side);
        }
        if (!meta.mixins().isEmpty()) {
            if (prepared != jar) {
                String allow = System.getProperty("puzzle.plus.mixins", "").trim();
                if (!allow.isEmpty()) {
                    java.util.Set<String> allowed = new java.util.HashSet<>(java.util.Arrays.asList(allow.split(",")));
                    java.util.List<String> kept = new java.util.ArrayList<>();
                    for (String config : mixins) {
                        String name = config.replace('\\', '/');
                        name = name.substring(name.lastIndexOf('/') + 1).trim();
                        if (allowed.contains(name)) {
                            kept.add(config);
                        }
                    }
                    warnings.add(meta.mixins().size() + " mixin config(s) for translated jar, "
                            + kept.size() + " kept from allowlist");
                    mixins = kept;
                } else {
                    // Handlers with @Inject/@ModifyVariable were stripped during translation; the remaining @Redirect/@ModifyArg injectors are layout independent.
                    warnings.add(meta.mixins().size()
                            + " mixin config(s) for translated jar (incompatible injectors stripped)");
                }
            } else {
                warnings.add(meta.mixins().size() + " mixin config(s) prepared for the Mixin engine");
            }
        }
        if (meta.depends().containsKey("fabric-api")) {
            warnings.add("depends on fabric-api; only the loader shim is implemented");
        }
        return new ModDescriptor(meta.id(), meta.version(), meta.name(), Platform.FABRIC, prepared,
                entrypoints, meta.depends(), mixins, warnings, "");
    }
}
