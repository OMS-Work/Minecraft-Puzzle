/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event.entity.player;

import net.minecraft.advancements.Advancement;
import net.minecraft.world.entity.player.Player;

/** Base class for advancement-related player events. */
public class AdvancementEvent extends PlayerEvent {

    private final Advancement advancement;

    public AdvancementEvent(Player player, Advancement advancement) {
        super(player);
        this.advancement = advancement;
    }

    public Advancement getAdvancement() {
        return advancement;
    }

    public static class AdvancementEarnEvent extends AdvancementEvent {
        public AdvancementEarnEvent(Player player, Advancement advancement) {
            super(player, advancement);
        }
    }
}
