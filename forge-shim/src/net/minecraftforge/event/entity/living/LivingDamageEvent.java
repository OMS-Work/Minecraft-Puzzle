/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
