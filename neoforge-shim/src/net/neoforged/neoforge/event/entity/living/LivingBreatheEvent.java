/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event.entity.living;

import net.minecraft.world.entity.LivingEntity;

/** Fired when a living entity's air supply is evaluated. */
public class LivingBreatheEvent extends LivingEvent {

    private boolean canBreathe;
    private int refillAirAmount;
    private int consumeAirAmount;

    public LivingBreatheEvent(LivingEntity entity, boolean canBreathe, int consumeAirAmount, int refillAirAmount) {
        super(entity);
        this.canBreathe = canBreathe;
        this.consumeAirAmount = consumeAirAmount;
        this.refillAirAmount = refillAirAmount;
    }

    public boolean canBreathe() {
        return canBreathe;
    }

    public void setCanBreathe(boolean canBreathe) {
        this.canBreathe = canBreathe;
    }

    public int getRefillAirAmount() {
        return refillAirAmount;
    }

    public void setRefillAirAmount(int refillAirAmount) {
        this.refillAirAmount = refillAirAmount;
    }

    public int getConsumeAirAmount() {
        return consumeAirAmount;
    }

    public void setConsumeAirAmount(int consumeAirAmount) {
        this.consumeAirAmount = consumeAirAmount;
    }

    public void consumeAir(int amount) {
        this.canBreathe = false;
        this.consumeAirAmount = amount;
    }
}
