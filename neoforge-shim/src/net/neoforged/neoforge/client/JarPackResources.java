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
package net.neoforged.neoforge.client;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.AbstractPackResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.IoSupplier;

/** Read-only pack that serves {@code assets/} and {@code data/} straight out of a mod jar. */
public final class JarPackResources extends AbstractPackResources {

    private static final Map<Path, Holder> HOLDERS = new ConcurrentHashMap<>();

    private final Path jar;
    private final Holder holder;

    private final boolean includeData;

    public JarPackResources(PackLocationInfo location, Path jar) {
        super(location);
        this.jar = jar;
        this.holder = HOLDERS.computeIfAbsent(jar, key -> new Holder());
        this.includeData = !Boolean.getBoolean("puzzle.packs.data.disabled");
    }

    /** One shared, never-closed zip handle and index per mod jar (pack instances come and go). */
    private static final class Holder {
        volatile ZipFile zip;
        volatile Map<String, ZipEntry> entries;
        final Map<String, Map<String, List<String>>> index = new ConcurrentHashMap<>();
        boolean failed;
    }

    private ZipFile zip() {
        ZipFile current = holder.zip;
        if (current != null) {
            return current;
        }
        synchronized (holder) {
            if (holder.zip == null && !holder.failed) {
                try {
                    ZipFile opened = new ZipFile(jar.toFile());
                    Map<String, ZipEntry> map = new LinkedHashMap<>();
                    for (ZipEntry entry : Collections.list(opened.entries())) {
                        if (!entry.isDirectory()) {
                            map.put(entry.getName(), entry);
                        }
                    }
                    holder.entries = map;
                    holder.zip = opened;
                } catch (IOException failure) {
                    holder.failed = true;
                }
            }
            return holder.zip;
        }
    }

    private boolean serves(PackType type) {
        return type != PackType.SERVER_DATA || includeData;
    }

    private Map<String, List<String>> paths(PackType type) {
        if (!serves(type)) {
            return Map.of();
        }
        Map<String, List<String>> cached = holder.index.get(type.getDirectory());
        if (cached != null) {
            return cached;
        }
        return holder.index.computeIfAbsent(type.getDirectory(), directory -> {
            Map<String, List<String>> byNamespace = new HashMap<>();
            ZipFile current = zip();
            Map<String, ZipEntry> entries = holder.entries;
            if (current == null || entries == null) {
                return byNamespace;
            }
            for (String name : entries.keySet()) {
                if (!name.startsWith(directory + "/")) {
                    continue;
                }
                int slash = name.indexOf('/', directory.length() + 1);
                if (slash <= directory.length() + 1) {
                    continue;
                }
                String namespace = name.substring(directory.length() + 1, slash);
                byNamespace.computeIfAbsent(namespace, key -> new ArrayList<>())
                        .add(name.substring(slash + 1));
            }
            return byNamespace;
        });
    }

    @Override
    public IoSupplier<InputStream> getRootResource(String... path) {
        ZipFile current = zip();
        if (current == null) {
            return null;
        }
        String name = String.join("/", path);
        ZipEntry entry = current.getEntry(name);
        if (entry == null) {
            return null;
        }
        return () -> current.getInputStream(entry);
    }

    @Override
    public IoSupplier<InputStream> getResource(PackType type, ResourceLocation location) {
        if (!serves(type)) {
            return null;
        }
        ZipFile current = zip();
        if (current == null) {
            return null;
        }
        ZipEntry entry = current.getEntry(
                type.getDirectory() + "/" + location.getNamespace() + "/" + location.getPath());
        if (entry == null) {
            return null;
        }
        return () -> current.getInputStream(entry);
    }

    @Override
    public void listResources(PackType type, String namespace, String path,
            net.minecraft.server.packs.PackResources.ResourceOutput output) {
        List<String> paths = paths(type).get(namespace);
        if (paths == null) {
            return;
        }
        ZipFile current = zip();
        if (current == null) {
            return;
        }
        String prefix = path.isEmpty() ? "" : path + "/";
        String directory = type.getDirectory() + "/" + namespace + "/";
        for (String relative : paths) {
            if (!prefix.isEmpty() && !relative.startsWith(prefix)) {
                continue;
            }
            if (relative.endsWith(".class")) {
                continue;
            }
            ResourceLocation id = ResourceLocation.tryBuild(namespace, relative);
            if (id != null) {
                ZipEntry entry = current.getEntry(directory + relative);
                if (entry != null) {
                    output.accept(id, () -> current.getInputStream(entry));
                }
            }
        }
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
        if (!serves(type)) {
            return Set.of();
        }
        return paths(type).keySet();
    }

    @Override
    public void close() {
        // Shared handle: pack instances are re-created on every resource reload.
    }
}
