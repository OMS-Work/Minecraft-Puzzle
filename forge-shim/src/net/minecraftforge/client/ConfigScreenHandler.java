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
