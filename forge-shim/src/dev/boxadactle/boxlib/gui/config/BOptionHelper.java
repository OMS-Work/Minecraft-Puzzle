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
package dev.boxadactle.boxlib.gui.config;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;

import java.util.function.Consumer;

/**
 * BoxLib config screen button-factory helpers (minimal subset used by CoordinatesDisplay 13.2.0).
 */
public interface BOptionHelper {

    default int getButtonHeight() {
        return buttonHeight();
    }

    default int getPadding() {
        return padding();
    }

    static int buttonHeight() {
        return 20;
    }

    static int padding() {
        return 4;
    }

    default Button createHalfCancelButton(int x, int y, Consumer<Button> onPress) {
        return Button.builder(CommonComponents.GUI_CANCEL, onPress::accept)
                .bounds(x, y, getButtonWidth() / 2, buttonHeight()).build();
    }

    default Button createHalfSaveButton(int x, int y, Consumer<Button> onPress) {
        return Button.builder(CommonComponents.GUI_DONE, onPress::accept)
                .bounds(x, y, getButtonWidth() / 2, buttonHeight()).build();
    }

    default Button createSaveButton(int x, int y, Consumer<Button> onPress) {
        return Button.builder(CommonComponents.GUI_DONE, onPress::accept)
                .bounds(x, y, getButtonWidth(), buttonHeight()).build();
    }

    default Button createCancelButton(int x, int y, Consumer<Button> onPress) {
        return Button.builder(CommonComponents.GUI_CANCEL, onPress::accept)
                .bounds(x, y, getButtonWidth(), buttonHeight()).build();
    }

    default Button createDoneButton(int x, int y, Consumer<Button> onPress) {
        return Button.builder(CommonComponents.GUI_DONE, onPress::accept)
                .bounds(x, y, getButtonWidth(), buttonHeight()).build();
    }

    default Button createBackButton(int x, int y, Screen parent) {
        return Button.builder(CommonComponents.GUI_BACK, button -> { })
                .bounds(x, y, getButtonWidth(), buttonHeight()).build();
    }

    default int getButtonWidth() {
        return 150;
    }
}