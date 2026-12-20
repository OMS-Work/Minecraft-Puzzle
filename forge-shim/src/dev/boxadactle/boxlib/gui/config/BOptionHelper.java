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