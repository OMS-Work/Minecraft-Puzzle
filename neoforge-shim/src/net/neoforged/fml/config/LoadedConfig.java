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
package net.neoforged.fml.config;

/** Minimal NeoForge LoadedConfig surface. */
public class LoadedConfig {

    private final Object data;
    private final java.nio.file.Path path;

    public LoadedConfig(com.electronwill.nightconfig.core.CommentedConfig config,
                        java.nio.file.Path path, ModConfig modConfig) {
        this.data = config;
        this.path = path;
    }

    public LoadedConfig(Object data) {
        this.data = data;
        this.path = null;
    }

    public java.nio.file.Path path() {
        return path;
    }

    public Object getConfigData() {
        return data;
    }
}
