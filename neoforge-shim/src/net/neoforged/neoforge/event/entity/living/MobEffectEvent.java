/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
