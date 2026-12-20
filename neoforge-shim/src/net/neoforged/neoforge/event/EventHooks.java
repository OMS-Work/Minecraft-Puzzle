/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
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
