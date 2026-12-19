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
package cpw.mods.jarhandling.impl;

import cpw.mods.jarhandling.SecureJar;
import java.io.InputStream;
import java.lang.module.ModuleDescriptor;
import java.net.URI;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.CodeSigner;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.jar.Manifest;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Minimal on-disk SecureJar implementation: enough for manifests, resources and root traversal. */
public final class Jar implements SecureJar {

    private static final Map<Path, FileSystem> FILESYSTEMS = new ConcurrentHashMap<>();

    private final Path path;
    private final ModuleDataProvider provider;

    public Jar(Path path) {
        this.path = path;
        this.provider = new Provider();
    }

    public Path getPrimaryPath() {
        return path;
    }

    public Path getRootPath() {
        if (path == null) {
            return Path.of("").toAbsolutePath();
        }
        FileSystem fs = FILESYSTEMS.get(path);
        if (fs == null) {
            try {
                fs = FileSystems.newFileSystem(URI.create("jar:" + path.toUri()), Map.of());
                FILESYSTEMS.put(path, fs);
            } catch (Throwable ignored) {
                fs = null;
            }
        }
        if (fs != null) {
            try {
                return fs.getPath("/");
            } catch (Throwable ignored) {
                // fall through
            }
        }
        Path absolute = path.toAbsolutePath();
        return absolute.getParent() != null ? absolute.getParent() : absolute;
    }

    public Path getPath(String first, String... more) {
        Path root = getRootPath();
        StringBuilder joined = new StringBuilder(first == null ? "" : first);
        if (more != null) {
            for (String part : more) {
                if (joined.length() > 0) {
                    joined.append('/');
                }
                joined.append(part);
            }
        }
        String relative = joined.toString();
        while (relative.startsWith("/")) {
            relative = relative.substring(1);
        }
        return relative.isEmpty() ? root : root.resolve(relative);
    }

    public String name() {
        return path == null ? "" : path.getFileName().toString();
    }

    public ModuleDataProvider moduleDataProvider() {
        return provider;
    }

    public List<String> getPackages() {
        TreeSet<String> packages = new TreeSet<>();
        if (path != null) {
            try (ZipFile zip = new ZipFile(path.toFile())) {
                var entries = zip.entries();
                while (entries.hasMoreElements()) {
                    String name = entries.nextElement().getName();
                    if (!name.endsWith(".class")) {
                        continue;
                    }
                    int slash = name.lastIndexOf('/');
                    if (slash > 0) {
                        packages.add(name.substring(0, slash).replace('/', '.'));
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return new ArrayList<>(packages);
    }

    private final class Provider implements ModuleDataProvider {

        public Manifest getManifest() {
            if (path != null) {
                try (ZipFile zip = new ZipFile(path.toFile())) {
                    ZipEntry entry = zip.getEntry("META-INF/MANIFEST.MF");
                    if (entry != null) {
                        try (InputStream in = zip.getInputStream(entry)) {
                            return new Manifest(in);
                        }
                    }
                } catch (Throwable ignored) {
                    // fall through
                }
            }
            return new Manifest();
        }

        public ModuleDescriptor descriptor() {
            return null;
        }

        public String name() {
            return Jar.this.name();
        }

        public Optional<Path> findFile(String resource) {
            if (path == null || resource == null) {
                return Optional.empty();
            }
            try (ZipFile zip = new ZipFile(path.toFile())) {
                if (zip.getEntry(resource) != null) {
                    return Optional.of(getPath(resource));
                }
            } catch (Throwable ignored) {
                // fall through
            }
            return Optional.empty();
        }

        public Optional<byte[]> open(String resource) {
            if (path == null || resource == null) {
                return Optional.empty();
            }
            try (ZipFile zip = new ZipFile(path.toFile())) {
                ZipEntry entry = zip.getEntry(resource);
                if (entry != null) {
                    try (InputStream in = zip.getInputStream(entry)) {
                        return Optional.of(in.readAllBytes());
                    }
                }
            } catch (Throwable ignored) {
                // fall through
            }
            return Optional.empty();
        }

        public URI uri() {
            return path == null ? null : path.toUri();
        }

        public CodeSigner[] verifyAndGetSigners(String name, byte[] bytes) {
            return null;
        }
    }
}
