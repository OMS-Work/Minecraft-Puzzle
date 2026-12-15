/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event;

import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/** Static event helper hooks fired from patched vanilla bytecode. */
public final class EventHooks {

    private EventHooks() {
    }

    public static void onChangedDimension(Object entity) {
    }

    /** Fires {@link BlockEvent.BreakEvent}; returns true when a listener cancelled the break. */
    public static boolean onBlockBreak(Level level, Player player, BlockPos pos, BlockState state) {
        BlockEvent.BreakEvent event = new BlockEvent.BreakEvent(level, pos, state, player);
        NeoForge.EVENT_BUS.post(event);
        return event.isCanceled();
    }

    /** Fires {@link LivingDamageEvent.Pre}; returns true when a listener cancelled the damage. */
    public static boolean onLivingDamagePre(LivingEntity entity, DamageSource source, float amount) {
        LivingDamageEvent.Pre event = new LivingDamageEvent.Pre(entity, source, amount);
        NeoForge.EVENT_BUS.post(event);
        return event.isCanceled();
    }

    /** Fires {@link LivingDeathEvent}. */
    public static void onLivingDeath(LivingEntity entity, DamageSource source) {
        NeoForge.EVENT_BUS.post(new LivingDeathEvent(entity, source));
    }
}
