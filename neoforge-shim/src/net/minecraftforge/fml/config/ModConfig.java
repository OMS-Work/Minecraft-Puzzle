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
package net.minecraftforge.fml.config;

/** Legacy Forge config type: several Fabric/ForgeConfigAPIPort code paths still reference {@code net.minecraftforge.fml.config.ModConfig}, so a compatible surface is provided. */
public class ModConfig {

    public enum Type {
        COMMON,
        CLIENT,
        SERVER,
        STARTUP;

        public String extension() {
            return name().toLowerCase();
        }
    }

    private final Type type;
    private final String modId;
    private final String fileName;

    public ModConfig(Type type, String modId, String fileName) {
        this.type = type;
        this.modId = modId;
        this.fileName = fileName;
    }

    public Type getType() {
        return type;
    }

    public String getModId() {
        return modId;
    }

    public String getFileName() {
        return fileName;
    }

    public String extension() {
        return type == null ? "common" : type.extension();
    }
}
