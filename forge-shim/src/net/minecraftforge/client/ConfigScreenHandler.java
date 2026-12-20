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
package net.minecraftforge.client;

import java.util.function.BiFunction;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.fml.IExtensionPoint;

/** Forge client config screen extension point (1.21.1 shape). */
public class ConfigScreenHandler {

    public ConfigScreenHandler() {
    }

    public record ConfigScreenFactory(BiFunction<Minecraft, Screen, Screen> screenFunction)
            implements IExtensionPoint<ConfigScreenFactory> {

        public ConfigScreenFactory(Function<Screen, Screen> screenFunction) {
            this((minecraft, screen) -> screenFunction.apply(screen));
        }
    }
}
