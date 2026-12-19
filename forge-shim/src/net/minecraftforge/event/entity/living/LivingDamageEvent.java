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
