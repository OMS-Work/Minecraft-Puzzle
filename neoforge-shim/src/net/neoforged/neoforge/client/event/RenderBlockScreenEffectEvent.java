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
package net.neoforged.neoforge.client.event;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.Event;

/** Fired before a full-screen block overlay (fire, water, ...) is rendered. */
public class RenderBlockScreenEffectEvent extends Event {

    public enum OverlayType {
        FIRE,
        BLOCK,
        WATER
    }

    private final Player player;
    private final PoseStack poseStack;
    private final MultiBufferSource bufferSource;
    private final OverlayType overlayType;
    private final int packedLight;

    public RenderBlockScreenEffectEvent(Player player, PoseStack poseStack,
                                        MultiBufferSource bufferSource, OverlayType overlayType,
                                        int packedLight) {
        this.player = player;
        this.poseStack = poseStack;
        this.bufferSource = bufferSource;
        this.overlayType = overlayType;
        this.packedLight = packedLight;
    }

    public Player getPlayer() {
        return player;
    }

    public PoseStack getPoseStack() {
        return poseStack;
    }

    public MultiBufferSource getBufferSource() {
        return bufferSource;
    }

    public OverlayType getOverlayType() {
        return overlayType;
    }

    public int getPackedLight() {
        return packedLight;
    }
}
