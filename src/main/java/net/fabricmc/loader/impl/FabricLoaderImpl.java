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
package net.fabricmc.loader.impl;

import net.fabricmc.loader.api.FabricLoader;

/** Abstract loader base: mods cast {@code FabricLoader.getInstance()} to this type, so Puzzle's shim extends it while keeping the actual implementation in the shim. */
public abstract class FabricLoaderImpl implements FabricLoader {

    public static volatile FabricLoaderImpl INSTANCE;

    static {
        try {
            Class.forName("dev.puzzle.shim.FabricLoaderShim", true, FabricLoaderImpl.class.getClassLoader());
        } catch (Throwable ignored) {
        }
    }

    protected FabricLoaderImpl() {
    }

    private static final net.fabricmc.loader.impl.game.GameProvider GAME_PROVIDER =
            new net.fabricmc.loader.impl.game.GameProvider() {
            };

    public net.fabricmc.loader.impl.game.GameProvider getGameProvider() {
        return GAME_PROVIDER;
    }
}
