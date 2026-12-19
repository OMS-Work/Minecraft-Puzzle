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
package net.neoforged.neoforge.event.entity.living;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

/** Family of events around mob effect application/removal. */
public class MobEffectEvent extends LivingEvent {

    private final MobEffectInstance effect;

    public MobEffectEvent(LivingEntity entity, MobEffectInstance effect) {
        super(entity);
        this.effect = effect;
    }

    public MobEffectInstance getEffectInstance() {
        return effect;
    }

    public static class Applicable extends MobEffectEvent implements ICancellableEvent {

        private Event.Result result = Event.Result.DEFAULT;

        public Applicable(LivingEntity entity, MobEffectInstance effect) {
            super(entity, effect);
        }

        @Override
        public Event.Result getResult() {
            return result;
        }

        @Override
        public void setResult(Event.Result result) {
            this.result = result;
        }
    }

    public static class Added extends Applicable {
        public Added(LivingEntity entity, MobEffectInstance effect) {
            super(entity, effect);
        }
    }

    public static class Removed extends MobEffectEvent {
        public Removed(LivingEntity entity, MobEffectInstance effect) {
            super(entity, effect);
        }
    }

    public static class Expired extends MobEffectEvent {
        public Expired(LivingEntity entity, MobEffectInstance effect) {
            super(entity, effect);
        }
    }

    /** Fired when a mob effect is about to be removed; cancellable. */
    public static class Remove extends MobEffectEvent implements ICancellableEvent {
        private final net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect;
        private final net.neoforged.neoforge.common.EffectCure cure;

        public Remove(LivingEntity entity, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect,
                      net.neoforged.neoforge.common.EffectCure cure) {
            super(entity, new MobEffectInstance(effect));
            this.effect = effect;
            this.cure = cure;
        }

        public Remove(LivingEntity entity, MobEffectInstance instance,
                      net.neoforged.neoforge.common.EffectCure cure) {
            super(entity, instance);
            this.effect = instance.getEffect();
            this.cure = cure;
        }

        public net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> getEffect() {
            return effect;
        }

        public net.neoforged.neoforge.common.EffectCure getCure() {
            return cure;
        }
    }
}
