/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
