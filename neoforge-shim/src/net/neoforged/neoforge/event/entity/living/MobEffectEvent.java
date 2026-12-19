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
