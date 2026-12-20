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
package net.minecraftforge.event.entity.living;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.Cancelable;

/**
 * Fired just before damage is applied to an entity.
 *
 * <p><strong>Documented bridge difference:</strong> real Forge fires {@code LivingDamageEvent} in
 * {@code LivingEntity.actuallyHurt} (after armor, potion and absorption modifiers have been
 * applied, so this is the final value). This bridge fires it alongside {@link LivingHurtEvent} at
 * the head of {@code LivingEntity#hurt}; the timing is a recorded semantic difference, not a
 * regression. Cancellation keeps the entity unhurt; {@link #setAmount(float)} rescales the
 * damage that the patched {@code hurt} call stores back into its damage local.</p>
 */
@Cancelable
public class LivingDamageEvent extends LivingEvent {

    private final DamageSource source;
    private float amount;

    public LivingDamageEvent(LivingEntity entity, DamageSource source, float amount) {
        super(entity);
        this.source = source;
        this.amount = amount;
    }

    public DamageSource getSource() {
        return source;
    }

    public float getAmount() {
        return amount;
    }

    public void setAmount(float amount) {
        this.amount = amount;
    }
}
