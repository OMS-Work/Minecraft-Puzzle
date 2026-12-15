/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
