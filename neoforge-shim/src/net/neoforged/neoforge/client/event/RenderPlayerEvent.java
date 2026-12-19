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

/** Player render events. */
public class RenderPlayerEvent extends Event {

    private final Player player;

    public RenderPlayerEvent(Player player, float partialTick, PoseStack poseStack,
                             MultiBufferSource bufferSource, int packedLight) {
        this.player = player;
    }

    public Player getEntity() {
        return player;
    }

    public static class Pre extends RenderPlayerEvent {
        public Pre(Player player, float partialTick, PoseStack poseStack,
                   MultiBufferSource bufferSource, int packedLight) {
            super(player, partialTick, poseStack, bufferSource, packedLight);
        }
    }

    public static class Post extends RenderPlayerEvent {
        public Post(Player player, float partialTick, PoseStack poseStack,
                    MultiBufferSource bufferSource, int packedLight) {
            super(player, partialTick, poseStack, bufferSource, packedLight);
        }
    }
}
