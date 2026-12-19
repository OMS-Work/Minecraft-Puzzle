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
package net.neoforged.neoforge.client;

import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.item.ClampedItemPropertyFunction;
import net.minecraft.client.renderer.item.ItemPropertyFunction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.function.Predicate;

/** Small bridges used by the bytecode-injected NeoForge vanilla members. */
public final class PuzzleClientBridges {

    private PuzzleClientBridges() {
    }

    @SuppressWarnings("unchecked")
    public static void applyRenderLayerTypes(Block block, ChunkRenderTypeSet types) {
        try {
            Field field = ItemBlockRenderTypes.class.getDeclaredField("TYPE_BY_BLOCK");
            field.setAccessible(true);
            Map<Block, RenderType> map = (Map<Block, RenderType>) field.get(null);
            if (types == null || types.asSet().isEmpty()) {
                map.remove(block);
                return;
            }
            RenderType chosen = null;
            for (RenderType candidate : new RenderType[]{RenderType.solid(), RenderType.cutout(),
                    RenderType.cutoutMipped(), RenderType.translucent()}) {
                if (types.contains(candidate)) {
                    chosen = candidate;
                    break;
                }
            }
            if (chosen == null) {
                chosen = types.asSet().iterator().next();
            }
            if (chosen != null) {
                map.put(block, chosen);
            }
        } catch (Throwable ignored) {
        }
    }

    @SuppressWarnings("unchecked")
    public static void applyRenderLayer(Block block, Predicate<RenderType> predicate) {
        try {
            Field field = ItemBlockRenderTypes.class.getDeclaredField("TYPE_BY_BLOCK");
            field.setAccessible(true);
            Map<Block, RenderType> map = (Map<Block, RenderType>) field.get(null);
            for (RenderType type : new RenderType[]{RenderType.solid(), RenderType.cutout(),
                    RenderType.cutoutMipped(), RenderType.translucent()}) {
                if (predicate.test(type)) {
                    map.put(block, type);
                    return;
                }
            }
            map.remove(block);
        } catch (Throwable ignored) {
        }
    }

    public static ClampedItemPropertyFunction clamp(ItemPropertyFunction function) {
        return function::call;
    }

    /** NeoForge's {@code getRenderLayers(BlockState)}: the single vanilla render layer as a set. */
    public static ChunkRenderTypeSet getRenderLayers(BlockState state) {
        RenderType type = ItemBlockRenderTypes.getChunkRenderType(state);
        return type == null ? ChunkRenderTypeSet.NONE : ChunkRenderTypeSet.of(type);
    }

    /** NeoForge's {@code ItemProperties.registerGeneric}: applies the predicate to every item. */
    public static ItemPropertyFunction registerGeneric(net.minecraft.resources.ResourceLocation id,
                                                       ItemPropertyFunction function) {
        try {
            var method = net.minecraft.client.renderer.item.ItemProperties.class.getDeclaredMethod(
                    "registerGeneric", net.minecraft.resources.ResourceLocation.class,
                    ClampedItemPropertyFunction.class);
            method.setAccessible(true);
            method.invoke(null, id, clamp(function));
        } catch (Throwable failure) {
            System.out.println("[Puzzle] registerGeneric failed: " + failure);
        }
        return function;
    }
}
