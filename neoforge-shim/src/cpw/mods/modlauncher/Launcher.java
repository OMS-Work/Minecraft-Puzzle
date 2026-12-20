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
package cpw.mods.modlauncher;

import cpw.mods.modlauncher.api.IModuleLayerManager;
import java.util.Optional;

/** Minimal stand-in for ModLauncher's launcher singleton. Puzzle is not ModLauncher, so layer probes report empty; mods that only feature-detect (early window hacks, workarounds) stay functional. */
public final class Launcher {
    public static final Launcher INSTANCE = new Launcher();

    private Launcher() {
    }

    public Optional<IModuleLayerManager> findLayerManager() {
        return Optional.empty();
    }

    public Optional<Object> findLayer(IModuleLayerManager.Layer layer) {
        return Optional.empty();
    }
}
