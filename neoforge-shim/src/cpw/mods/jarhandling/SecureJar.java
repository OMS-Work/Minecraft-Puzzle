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
