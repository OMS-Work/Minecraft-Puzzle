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
package cpw.mods.jarhandling;

import java.lang.module.ModuleDescriptor;
import java.net.URI;
import java.nio.file.Path;
import java.security.CodeSigner;
import java.util.List;
import java.util.Optional;
import java.util.jar.Manifest;

/** Minimal SecureJar API used by mods inspecting their own mod file. */
public interface SecureJar {

    interface ModuleDataProvider {
        Manifest getManifest();

        ModuleDescriptor descriptor();

        String name();

        Optional<Path> findFile(String path);

        Optional<byte[]> open(String path);

        URI uri();

        CodeSigner[] verifyAndGetSigners(String name, byte[] bytes);
    }

    static SecureJar from(JarContents contents) {
        return new cpw.mods.jarhandling.impl.Jar(contents == null ? null : contents.getPrimaryPath());
    }

    static SecureJar from(JarContents contents, JarMetadata metadata) {
        return from(contents);
    }

    static SecureJar from(Path... paths) {
        return new cpw.mods.jarhandling.impl.Jar(paths == null || paths.length == 0 ? null : paths[0]);
    }

    Path getPrimaryPath();

    Path getRootPath();

    Path getPath(String first, String... more);

    String name();

    ModuleDataProvider moduleDataProvider();

    default List<String> getPackages() {
        return List.of();
    }
}
