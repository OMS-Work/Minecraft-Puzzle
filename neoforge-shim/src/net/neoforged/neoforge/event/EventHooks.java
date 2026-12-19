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
