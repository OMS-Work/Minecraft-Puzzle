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

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * BoxLib config screen base class (minimal shape from BoxLib 14.4.2).
 *
 * <p>CoordinatesDisplay 13.2.0's {@code ConfigScreen} extends this class, stores the parent screen
 * in the inherited {@link #parent} field and overrides {@link #getName()},
 * {@link #initFooter(int, int)} and {@link #initConfigButtons()}. BoxLib is a separate prerequisite
 * mod; this class only acts as a fallback when BoxLib is not installed. The interactive client
 * widgets ({@code BBooleanButton}, {@code BConfigScreenButton}, ...) are not shimmed, so the
 * config screen contents are not functional here.</p>
 */
public abstract class BOptionScreen extends Screen implements BOptionHelper {

    protected Screen parent;
    protected Button saveButton;
    private final List<BOptionEntry<?>> configLines = new ArrayList<>();

    protected BOptionScreen(Screen parent) {
        super(Component.literal("Config Screen"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();
        initConfigButtons();
        initFooter(this.width, this.height);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void tick() {
        super.tick();
    }

    protected abstract Component getName();

    protected abstract void initFooter(int width, int height);

    protected abstract void initConfigButtons();

    protected BOptionEntry<?> addConfigOption(BOptionEntry<?> entry) {
        this.configLines.add(entry);
        return entry;
    }

    @SuppressWarnings("unchecked")
    protected <T extends BOptionEntry<?>> T addConfigLine(T entry) {
        this.configLines.add(entry);
        return (T) entry;
    }

    protected Button setSaveButton(Button button) {
        this.saveButton = button;
        return button;
    }

    protected List<BOptionEntry<?>> getConfigLines() {
        return Collections.unmodifiableList(this.configLines);
    }

    /** Screen factory used by {@code BConfigScreenButton} to open child config screens. */
    public interface Provider<T extends Screen> {

        T createScreen(Screen parent);
    }
}