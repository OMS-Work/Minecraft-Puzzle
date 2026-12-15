/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
