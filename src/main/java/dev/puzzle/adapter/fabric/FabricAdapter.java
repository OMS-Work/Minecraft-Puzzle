/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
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
        LanguageAdapters.register(meta.languageAdapters());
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
                entrypoints, meta.depends(), mixins, warnings, "", meta.entrypointAdapters());
    }
}
