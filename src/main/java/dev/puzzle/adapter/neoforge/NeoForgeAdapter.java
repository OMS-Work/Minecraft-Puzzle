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
package dev.puzzle.adapter.neoforge;

import dev.puzzle.adapter.AdapterContext;
import dev.puzzle.adapter.ModAdapter;
import dev.puzzle.adapter.ModDescriptor;
import dev.puzzle.adapter.Platform;
import dev.puzzle.adapter.UnsupportedPlatformException;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Opcodes;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Loads NeoForge mods. NeoForge mods are compiled against Mojmap (the same namespace Puzzle runs), so no bytecode remapping is needed - only metadata translation plus a {@code @Mod} class lookup. */
public final class NeoForgeAdapter implements ModAdapter, dev.puzzle.kernel.spi.PlatformAdapter {

    @Override
    public String id() {
        return Platform.NEOFORGE.id();
    }

    @Override
    public dev.puzzle.kernel.spi.RegistryMode registryMode() {
        return dev.puzzle.kernel.spi.RegistryMode.STAGED;
    }

    public static final String METADATA = "META-INF/neoforge.mods.toml";
    private static final String MOD_ANNOTATION = "Lnet/neoforged/fml/common/Mod;";
    private static final String SUBSCRIBER_ANNOTATION =
            "Lnet/neoforged/fml/common/EventBusSubscriber;";
    private static final String ONLY_IN_ANNOTATION = "Lnet/neoforged/api/distmarker/OnlyIn;";

    @Override
    public Platform platform() {
        return Platform.NEOFORGE;
    }

    @Override
    public boolean matches(Path jar) {
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            return zip.getEntry(METADATA) != null;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public ModDescriptor read(Path jar, AdapterContext context) throws Exception {
        String toml;
        java.util.List<String> fabricMixins = java.util.List.of();
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            try (InputStream in = zip.getInputStream(zip.getEntry(METADATA))) {
                toml = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
            // Connector-style jars ship fabric.mod.json next to neoforge.mods.toml; their mixin configs are only declared in the Fabric metadata.
            var fabricJson = zip.getEntry("fabric.mod.json");
            if (fabricJson != null) {
                try (InputStream in = zip.getInputStream(fabricJson)) {
                    fabricMixins = parseFabricMixins(new String(in.readAllBytes(), StandardCharsets.UTF_8));
                }
            }
        }
        String modId = scalar(toml, "modId");
        if (modId == null) {
            throw new UnsupportedPlatformException("neoforge.mods.toml has no modId");
        }
        // Connector-ported jars ship a placeholder neoforge.mods.toml and a real fabric.mod.json.
        if (java.util.regex.Pattern.compile("\"connector:placeholder\"\\s*=\\s*true")
                .matcher(toml).find()) {
            throw new UnsupportedPlatformException("connector placeholder metadata");
        }
        String version = scalar(toml, "version");
        String name = scalar(toml, "displayName");
        java.util.List<String> mixinConfigs = new java.util.ArrayList<>(parseMixinConfigs(toml));
        for (String config : fabricMixins) {
            if (!mixinConfigs.contains(config)) {
                mixinConfigs.add(config);
            }
        }
        java.util.Map<String, String> depends = parseDependencies(toml, modId);
        java.util.List<String> subscribers = new java.util.ArrayList<>();
        java.util.List<String> clientSubscribers = new java.util.ArrayList<>();
        String[] modClasses = findModClasses(jar, modId, subscribers, clientSubscribers);
        if (modClasses[0] == null && modClasses[1] == null) {
            // Bundled jars (e.g. Create: Aeronautics) carry their mods in META-INF/jarjar; keep the container registered so nested jars are discovered, but without entrypoints.
            System.out.println("[Puzzle] NeoForge bundle " + modId + " (nested jars only)");
            return new ModDescriptor(modId, version == null ? "1.0.0" : version,
                    name == null ? modId : name, Platform.NEOFORGE, jar,
                    Map.of(), depends, mixinConfigs, List.of(), "");
        }
        java.util.Map<String, java.util.List<String>> entrypoints = new java.util.LinkedHashMap<>();
        if (modClasses[0] != null) {
            entrypoints.put("main", List.of(modClasses[0]));
        }
        if (modClasses[1] != null) {
            entrypoints.put("client", List.of(modClasses[1]));
        }
        if (!subscribers.isEmpty()) {
            entrypoints.put("subscriber", List.copyOf(subscribers));
        }
        if (!clientSubscribers.isEmpty()) {
            entrypoints.put("subscriberClient", List.copyOf(clientSubscribers));
        }
        System.out.println("[Puzzle] NeoForge mod " + modId + " -> " + modClasses[0]
                + (modClasses[1] != null ? " (client " + modClasses[1] + ")" : ""));
        return new ModDescriptor(modId, version == null ? "1.0.0" : version,
                name == null ? modId : name, Platform.NEOFORGE, jar,
                entrypoints, depends, mixinConfigs, List.of(), "");
    }

    /** Fabric declares mixins as {@code "mixins": ["a.mixins.json", {"config": "b.mixins.json"}]}. */
    private static java.util.List<String> parseFabricMixins(String json) {
        java.util.List<String> configs = new java.util.ArrayList<>();
        var matcher = java.util.regex.Pattern
                .compile("(?s)\"mixins\"\\s*:\\s*\\[(.*?)]")
                .matcher(json);
        if (matcher.find()) {
            var entries = java.util.regex.Pattern.compile("\"([^\"]+\\.mixins\\.json)\"")
                    .matcher(matcher.group(1));
            while (entries.find()) {
                configs.add(entries.group(1));
            }
        }
        return configs;
    }

    /** NeoForge declares mixins as {@code [[mixins]] config="..."} in neoforge.mods.toml. */
    private static java.util.List<String> parseMixinConfigs(String toml) {
        java.util.List<String> configs = new java.util.ArrayList<>();
        var matcher = java.util.regex.Pattern
                .compile("(?s)\\[\\[mixins\\]\\](.*?)(?=\\[\\[|$)")
                .matcher(toml);
        while (matcher.find()) {
            var config = java.util.regex.Pattern.compile("config\\s*=\\s*\"([^\"]+)\"")
                    .matcher(matcher.group(1));
            while (config.find()) {
                configs.add(config.group(1));
            }
        }
        return configs;
    }

    /** NeoForge declares dependencies as {@code [[dependencies.<modId>]] modId="..."} tables. */
    private static java.util.Map<String, String> parseDependencies(String toml, String modId) {
        java.util.Map<String, String> deps = new java.util.LinkedHashMap<>();
        var section = java.util.regex.Pattern
                .compile("(?s)\\[\\[dependencies\\." + java.util.regex.Pattern.quote(modId) + "\\]\\](.*?)(?=\\[\\[|\\z)")
                .matcher(toml);
        while (section.find()) {
            var depMatcher = java.util.regex.Pattern.compile("modId\\s*=\\s*\"([^\"]+)\"")
                    .matcher(section.group(1));
            var verMatcher = java.util.regex.Pattern.compile("versionRange\\s*=\\s*\"([^\"]+)\"")
                    .matcher(section.group(1));
            String dep = depMatcher.find() ? depMatcher.group(1) : null;
            String ver = verMatcher.find() ? verMatcher.group(1) : "";
            if (dep != null) {
                deps.put(dep, ver);
            }
        }
        return deps;
    }

    private static String scalar(String toml, String key) {
        var matcher = java.util.regex.Pattern
                .compile("(?m)^\\s*" + java.util.regex.Pattern.quote(key) + "\\s*=\\s*\"([^\"]*)\"")
                .matcher(toml);
        return matcher.find() ? matcher.group(1) : null;
    }

    /** Returns {@code [mainClass, clientClass]} (clientClass may be null). */
    private static String[] findModClasses(Path jar, String modId,
            java.util.List<String> subscribers, java.util.List<String> clientSubscribers)
            throws Exception {
        String main = null;
        String client = null;
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            var entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                String entryName = entry.getName();
                if (!entryName.endsWith(".class") || entryName.contains("META-INF/")) {
                    continue;
                }
                try (InputStream in = zip.getInputStream(entry)) {
                    String[] found = modAnnotationValue(new ClassReader(in.readAllBytes()));
                    String className = entryName.substring(0, entryName.length() - 6).replace('/', '.');
                    if (found[2] != null) {
                        if ("client".equals(found[1])) {
                            clientSubscribers.add(className);
                        } else {
                            subscribers.add(className);
                        }
                    }
                    if (modId.equals(found[0])) {
                        if ("client".equals(found[1])) {
                            if (client == null) {
                                client = className;
                            }
                        } else if (main == null) {
                            main = className;
                        }
                    }
                } catch (Throwable ignored) {
                    // skip unreadable class
                }
            }
        }
        return new String[] {main, client};
    }

    /** Returns {@code [modId, "client"|null]} where the second element marks a client-only entrypoint (either {@code @Mod(dist = {Dist.CLIENT})} or {@code @OnlyIn(Dist.CLIENT)}). */
    private static String[] modAnnotationValue(ClassReader reader) {
        String[] value = {null, null, null};
        reader.accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                if (MOD_ANNOTATION.equals(descriptor)) {
                    return new AnnotationVisitor(Opcodes.ASM9) {
                        @Override
                        public void visit(String name, Object v) {
                            if ("value".equals(name) && v instanceof String s) {
                                value[0] = s;
                            }
                        }

                        @Override
                        public AnnotationVisitor visitArray(String name) {
                            if ("dist".equals(name)) {
                                return new AnnotationVisitor(Opcodes.ASM9) {
                                    private boolean hasAny;
                                    private boolean onlyClient = true;

                                    @Override
                                    public void visitEnum(String n, String desc, String val) {
                                        hasAny = true;
                                        if (!"CLIENT".equals(val)) {
                                            onlyClient = false;
                                        }
                                    }

                                    @Override
                                    public void visitEnd() {
                                        if (hasAny && onlyClient) {
                                            value[1] = "client";
                                        }
                                    }
                                };
                            }
                            return null;
                        }
                    };
                }
                if (SUBSCRIBER_ANNOTATION.equals(descriptor)) {
                    value[2] = "subscriber";
                    return new AnnotationVisitor(Opcodes.ASM9) {
                        private boolean hasAny;
                        private boolean onlyClient = true;

                        @Override
                        public AnnotationVisitor visitArray(String name) {
                            if (!"value".equals(name)) {
                                return null;
                            }
                            return new AnnotationVisitor(Opcodes.ASM9) {
                                @Override
                                public void visitEnum(String n, String desc, String val) {
                                    hasAny = true;
                                    if (!"CLIENT".equals(val)) {
                                        onlyClient = false;
                                    }
                                }

                                @Override
                                public void visitEnd() {
                                    if (hasAny && onlyClient) {
                                        value[1] = "client";
                                    }
                                }
                            };
                        }
                    };
                }
                if (ONLY_IN_ANNOTATION.equals(descriptor)) {
                    return new AnnotationVisitor(Opcodes.ASM9) {
                        @Override
                        public void visitEnum(String name, String desc, String val) {
                            if ("value".equals(name) && "CLIENT".equals(val)) {
                                value[1] = "client";
                            }
                        }
                    };
                }
                return null;
            }
        }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return value;
    }
}
