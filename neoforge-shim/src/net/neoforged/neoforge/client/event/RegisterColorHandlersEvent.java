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

import net.minecraft.client.color.block.BlockColor;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.color.item.ItemColor;
import net.minecraft.client.color.item.ItemColors;
import net.minecraft.world.level.ItemLike;
import net.neoforged.bus.api.Event;

/** Colour provider registration events. */
public abstract class RegisterColorHandlersEvent extends Event {

    /** Item tint registration. */
    public static class Item extends RegisterColorHandlersEvent {
        private final ItemColors colors;

        public Item(ItemColors colors) {
            this.colors = colors;
        }

        public Item() {
            this(ClientRegistrationDriver.itemColors());
        }

        public void register(ItemColor color, ItemLike... items) {
            if (colors != null && color != null && items != null) {
                colors.register(color, items);
                ClientRegistrationDriver.noteItemColor();
            }
        }

        public ItemColors getItemColors() {
            return colors;
        }
    }

    /** Block tint registration. */
    public static class Block extends RegisterColorHandlersEvent {
        private final BlockColors colors;

        public Block(BlockColors colors) {
            this.colors = colors;
        }

        public Block() {
            this(ClientRegistrationDriver.blockColors());
        }

        public void register(BlockColor color, net.minecraft.world.level.block.Block... blocks) {
            if (colors != null && color != null && blocks != null) {
                colors.register(color, blocks);
                ClientRegistrationDriver.noteBlockColor();
            }
        }

        public BlockColors getBlockColors() {
            return colors;
        }
    }

    /** Colour resolver registration (foliage, water, ...). */
    public static class ColorResolvers extends RegisterColorHandlersEvent {
        private final com.google.common.collect.ImmutableList.Builder<net.minecraft.world.level.ColorResolver> builder;

        public ColorResolvers() {
            this(null);
        }

        public ColorResolvers(com.google.common.collect.ImmutableList.Builder<net.minecraft.world.level.ColorResolver> builder) {
            this.builder = builder;
        }

        public void register(net.minecraft.world.level.ColorResolver resolver) {
            if (builder != null && resolver != null) {
                builder.add(resolver);
            }
        }
    }
}
