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
package net.neoforged.neoforge.client.gui;

/** Identifiers of vanilla GUI layers. */
public final class VanillaGuiLayers {

    public static final net.minecraft.resources.ResourceLocation HOTBAR =
            net.minecraft.resources.ResourceLocation.withDefaultNamespace("hotbar");
    public static final net.minecraft.resources.ResourceLocation EXPERIENCE_BAR =
            net.minecraft.resources.ResourceLocation.withDefaultNamespace("experience_bar");
    public static final net.minecraft.resources.ResourceLocation CROSSHAIR =
            net.minecraft.resources.ResourceLocation.withDefaultNamespace("crosshair");
    public static final net.minecraft.resources.ResourceLocation PLAYER_HEALTH =
            net.minecraft.resources.ResourceLocation.withDefaultNamespace("player_health");
    public static final net.minecraft.resources.ResourceLocation CAMERA_OVERLAYS =
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("neoforge", "camera_overlays");
    public static final net.minecraft.resources.ResourceLocation AIR_LEVEL =
            net.minecraft.resources.ResourceLocation.withDefaultNamespace("air_level");
    public static final net.minecraft.resources.ResourceLocation FOOD_LEVEL =
            net.minecraft.resources.ResourceLocation.withDefaultNamespace("food_level");

    private VanillaGuiLayers() {
    }
}
