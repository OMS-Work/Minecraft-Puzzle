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
package net.fabricmc.loader.impl.launch;

/** Minimal launcher base surface for mods that reference loader internals. */
public final class FabricLauncherBase {

    private static final net.fabricmc.loader.api.MappingResolver MAPPINGS =
            new net.fabricmc.loader.api.MappingResolver() {
                @Override
                public String getCurrentNamespace() {
                    return "named";
                }
            };

    private static java.util.function.Consumer<java.nio.file.Path> classPathAdder;

    private FabricLauncherBase() {
    }

    public static void setClassPathAdder(java.util.function.Consumer<java.nio.file.Path> adder) {
        classPathAdder = adder;
    }

    public static net.fabricmc.loader.api.MappingResolver getMappingResolver() {
        return MAPPINGS;
    }

    public static ClassLoader getClassLoader() {
        return FabricLauncherBase.class.getClassLoader();
    }

    private static final FabricLauncher LAUNCHER = new FabricLauncher() {
        @Override
        public String getTargetNamespace() {
            return "named";
        }

        @Override
        public boolean isDevelopment() {
            return false;
        }

        @Override
        public ClassLoader getClassLoader() {
            return FabricLauncherBase.class.getClassLoader();
        }

        @Override
        public java.util.List<java.nio.file.Path> getClassPath() {
            return java.util.List.of();
        }

        @Override
        public void addToClassPath(java.nio.file.Path path, String... allowedPrefixes) {
            if (classPathAdder != null && path != null) {
                classPathAdder.accept(path);
            }
        }

        @Override
        public void addToClassPath(java.nio.file.Path path) {
            addToClassPath(path, new String[0]);
        }
    };

    public static FabricLauncher getLauncher() {
        return LAUNCHER;
    }
}
