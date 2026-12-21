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
package net.fabricmc.fabric.api.entity.event.v1;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/** Server living entity lifecycle events. */
public final class ServerLivingEntityEvents {

    public interface AllowDamage {
        boolean allowDamage(LivingEntity entity, DamageSource source, float amount);
    }

    public interface AfterDamage {
        void afterDamage(LivingEntity entity, DamageSource source, float amount, float healthBefore, boolean wasAlive);
    }

    public interface AllowDeath {
        boolean allowDeath(LivingEntity entity, DamageSource source, float amount);
    }

    public interface AfterDeath {
        void afterDeath(LivingEntity entity, DamageSource source);
    }

    public interface MobConversion {
        void onConversion(Mob from, Mob to, boolean keepEquipment);
    }

    public static final Event<AllowDamage> ALLOW_DAMAGE = EventFactory.createArrayBacked(AllowDamage.class,
            listeners -> (entity, source, amount) -> {
                for (AllowDamage listener : listeners) {
                    if (!listener.allowDamage(entity, source, amount)) {
                        return false;
                    }
                }
                return true;
            });

    public static final Event<AfterDamage> AFTER_DAMAGE = EventFactory.createArrayBacked(AfterDamage.class,
            listeners -> (entity, source, amount, healthBefore, wasAlive) -> {
                for (AfterDamage listener : listeners) {
                    listener.afterDamage(entity, source, amount, healthBefore, wasAlive);
                }
            });

    public static final Event<AllowDeath> ALLOW_DEATH = EventFactory.createArrayBacked(AllowDeath.class,
            listeners -> (entity, source, amount) -> {
                for (AllowDeath listener : listeners) {
                    if (!listener.allowDeath(entity, source, amount)) {
                        return false;
                    }
                }
                return true;
            });

    public static final Event<AfterDeath> AFTER_DEATH = EventFactory.createArrayBacked(AfterDeath.class,
            listeners -> (entity, source) -> {
                for (AfterDeath listener : listeners) {
                    listener.afterDeath(entity, source);
                }
            });

    public static final Event<MobConversion> MOB_CONVERSION = EventFactory.createArrayBacked(MobConversion.class,
            listeners -> (from, to, keepEquipment) -> {
                for (MobConversion listener : listeners) {
                    listener.onConversion(from, to, keepEquipment);
                }
            });

    private ServerLivingEntityEvents() {
    }
}
