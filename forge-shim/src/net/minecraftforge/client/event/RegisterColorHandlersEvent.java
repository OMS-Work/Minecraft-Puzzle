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
package net.minecraftforge.client.event;

import com.google.common.collect.ImmutableList;
import net.minecraft.client.color.block.BlockColor;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.color.item.ItemColor;
import net.minecraft.client.color.item.ItemColors;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

/**
 * Block / item color handler registration events (1.21.1 shape).
 *
 * <p>Registration methods delegate to the vanilla {@link BlockColors} / {@link ItemColors}
 * registries, matching the reference Forge event. The events are posted to each Forge mod bus from
 * the client setup window in {@code ForgeLifecycleDriver.postClientSetup()}; the same vanilla
 * registries are aggregated by the NeoForge client registration driver.</p>
 */
public abstract class RegisterColorHandlersEvent extends Event implements IModBusEvent {

    protected RegisterColorHandlersEvent() {
    }

    /** Fired for registering block color handlers. */
    public static class Block extends RegisterColorHandlersEvent {

        private final BlockColors blockColors;

        public Block(BlockColors blockColors) {
            this.blockColors = blockColors;
        }

        /** @return the block colors registry */
        public BlockColors getBlockColors() {
            return blockColors;
        }

        /** Registers a {@link BlockColor} instance for a set of blocks. */
        public void register(BlockColor blockColor, net.minecraft.world.level.block.Block... blocks) {
            if (blockColors != null && blockColor != null && blocks != null) {
                blockColors.register(blockColor, blocks);
            }
        }
    }

    /** Fired for registering item color handlers. */
    public static class Item extends RegisterColorHandlersEvent {

        private final ItemColors itemColors;
        private final BlockColors blockColors;

        public Item(ItemColors itemColors, BlockColors blockColors) {
            this.itemColors = itemColors;
            this.blockColors = blockColors;
        }

        /** @return the item colors registry */
        public ItemColors getItemColors() {
            return itemColors;
        }

        /** @return the block colors registry (reference / delegation only) */
        public BlockColors getBlockColors() {
            return blockColors;
        }

        /** Registers an {@link ItemColor} instance for a set of items. */
        public void register(ItemColor itemColor, ItemLike... items) {
            if (itemColors != null && itemColor != null && items != null) {
                itemColors.register(itemColor, items);
            }
        }
    }

    /** Allows registration of custom {@link ColorResolver} implementations. */
    public static class ColorResolvers extends RegisterColorHandlersEvent {

        private final ImmutableList.Builder<ColorResolver> builder;

        public ColorResolvers(ImmutableList.Builder<ColorResolver> builder) {
            this.builder = builder;
        }

        /** Registers a {@link ColorResolver} for block tint lookups. */
        public void register(ColorResolver resolver) {
            if (builder != null && resolver != null) {
                builder.add(resolver);
            }
        }
    }
}
