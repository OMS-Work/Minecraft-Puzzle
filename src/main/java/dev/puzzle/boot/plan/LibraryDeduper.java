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

import dev.puzzle.adapter.ModDescriptor;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Collapses the nested-jar list so that duplicate Fabric modules, duplicate singleton services and duplicate bundled libraries each appear only once. */
public final class LibraryDeduper {

    private LibraryDeduper() {
    }

    public static List<Path> dedup(List<Path> nested, List<ModDescriptor> mods) {
        // Fabric API modules are often bundled by several mods at different versions; keeping all of them duplicates mixin accessors. Keep only the newest version of each fabric-* module.
        Map<String, Path> fabricModules = new LinkedHashMap<>();
        for (Path jar : nested) {
            String id = singleModId(jar);
            boolean singleton = id != null && (id.equals("jei") || id.startsWith("kotlinforforge")
                    || id.equals("kffmod") || id.equals("kfflang"));
            if (id != null && (id.startsWith("fabric-") || singleton)) {
                Path previous = fabricModules.get(id);
                if (previous == null || versionOf(jar).compareTo(versionOf(previous)) > 0) {
                    fabricModules.put(id, jar);
                }
            }
        }
        Set<Path> keptFabricModules = new HashSet<>(fabricModules.values());
        Set<String> topLevelIds = new HashSet<>();
        for (ModDescriptor mod : mods) {
            topLevelIds.add(mod.id());
        }
        List<Path> deduped = new ArrayList<>();
        Set<String> librarySignatures = new HashSet<>();
        Set<String> singletonServices = new HashSet<>();
        for (Path jar : nested) {
            String id = singleModId(jar);
            if (hasDuplicateService(jar, singletonServices)) {
                continue; // same singleton service (e.g. mezz config) already provided
            }
            if (id == null) {
                String signature = serviceSignature(jar);
                if (signature != null && !librarySignatures.add(signature)) {
                    continue; // same bundled library already present (duplicate ServiceLoader providers)
                }
            }
            if (id != null && id.startsWith("fabric-")
                    && !keptFabricModules.contains(jar)) {
                continue;
            }
            deduped.add(jar);
        }
        return deduped;
    }

    /** Single mod id from a nested jar, or null when it declares zero/multiple mods. */
    static String singleModId(Path jar) {
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(jar.toFile())) {
            java.util.zip.ZipEntry fabric = zip.getEntry("fabric.mod.json");
            if (fabric != null) {
                String text = new String(zip.getInputStream(fabric).readAllBytes(),
                        java.nio.charset.StandardCharsets.UTF_8);
                var m = java.util.regex.Pattern.compile("\"id\"\\s*:\\s*\"([^\"]+)\"")
                        .matcher(text);
                return m.find() ? m.group(1) : null;
            }
            java.util.zip.ZipEntry neo = zip.getEntry("META-INF/neoforge.mods.toml");
            java.util.zip.ZipEntry forge = zip.getEntry("META-INF/mods.toml");
            java.util.zip.ZipEntry meta = neo != null ? neo : forge;
            if (meta != null) {
                String text = new String(zip.getInputStream(meta).readAllBytes(),
                        java.nio.charset.StandardCharsets.UTF_8);
                var m = java.util.regex.Pattern
                        .compile("(?m)^\\s*modId\\s*=\\s*\"([^\"]+)\"")
                        .matcher(text);
                String first = null;
                int count = 0;
                while (m.find()) {
                    if (first == null) {
                        first = m.group(1);
                    }
                    count++;
                }
                return count == 1 ? first : null;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    static String versionOf(Path jar) {
        String name = jar.getFileName().toString();
        var m = java.util.regex.Pattern.compile("(\\d+(?:\\.\\d+)+)").matcher(name);
        return m.find() ? m.group(1) : "0";
    }

    /** Keeps only the first provider of services that must be unique. */
    static boolean hasDuplicateService(Path jar, Set<String> seen) {
        List<String> unique = List.of(
                "META-INF/services/net.mezzdev.config.api.Configs$IConfigProvider");
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(jar.toFile())) {
            boolean duplicate = false;
            for (String service : unique) {
                if (zip.getEntry(service) != null && !seen.add(service)) {
                    duplicate = true;
                }
            }
            return duplicate;
        } catch (Throwable failure) {
            return false;
        }
    }

    /** Service-provider signature for metadata-less bundled libraries. */
    static String serviceSignature(Path jar) {
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(jar.toFile())) {
            StringBuilder signature = new StringBuilder();
            boolean any = false;
            for (var entry : zip.stream().filter(e -> e.getName().startsWith("META-INF/services/"))
                    .sorted(java.util.Comparator.comparing(java.util.zip.ZipEntry::getName))
                    .toList()) {
                any = true;
                signature.append(entry.getName()).append('=')
                        .append(java.util.HexFormat.of().formatHex(
                                java.security.MessageDigest.getInstance("SHA-256")
                                        .digest(zip.getInputStream(entry).readAllBytes())))
                        .append('\n');
            }
            return any ? java.util.HexFormat.of().formatHex(
                    java.security.MessageDigest.getInstance("SHA-256")
                            .digest(signature.toString().getBytes())) : null;
        } catch (Throwable failure) {
            return null;
        }
    }
}
