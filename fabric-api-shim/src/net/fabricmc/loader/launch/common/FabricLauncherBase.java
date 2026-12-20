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
package net.fabricmc.loader.launch.common;

import net.fabricmc.loader.api.MappingResolver;

/** Pre-1.21 Fabric Loader exposed its launcher through this package. Older mods still link against it, so forward to the current implementation. */
public final class FabricLauncherBase {

    private FabricLauncherBase() {
    }

    public static MappingResolver getMappingResolver() {
        return net.fabricmc.loader.impl.launch.FabricLauncherBase.getMappingResolver();
    }

    public static boolean isDevelopmentEnvironment() {
        return false;
    }

    private static final FabricLauncher LAUNCHER = new FabricLauncher() {
        @Override
        public MappingResolver getMappingResolver() {
            return FabricLauncherBase.getMappingResolver();
        }
    };

    public static FabricLauncher getLauncher() {
        return LAUNCHER;
    }
}
