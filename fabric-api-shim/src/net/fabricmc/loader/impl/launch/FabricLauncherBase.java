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
