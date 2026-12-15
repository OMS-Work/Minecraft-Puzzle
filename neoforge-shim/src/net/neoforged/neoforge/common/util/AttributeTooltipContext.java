/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common.util;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;

/** Context passed to attribute tooltip events. */
public interface AttributeTooltipContext {

    Player player();

    TooltipFlag flag();

    Item.TooltipContext tooltipContext();

    static AttributeTooltipContext of(Player player, Item.TooltipContext tooltipContext, TooltipFlag flag) {
        return new AttributeTooltipContext() {
            @Override
            public Player player() {
                return player;
            }

            @Override
            public TooltipFlag flag() {
                return flag;
            }

            @Override
            public Item.TooltipContext tooltipContext() {
                return tooltipContext;
            }
        };
    }
}
