/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event.entity.player;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Critical hit event. */
public class CriticalHitEvent extends PlayerEvent {

    private final Entity target;
    private final boolean vanillaCritical;
    private boolean critical;
    private final float damageModifier;

    public CriticalHitEvent(Player player, Entity target, boolean vanillaCritical,
                            float damageModifier) {
        super(player);
        this.target = target;
        this.vanillaCritical = vanillaCritical;
        this.critical = vanillaCritical;
        this.damageModifier = damageModifier;
    }

    public Entity getTarget() {
        return target;
    }

    public boolean isVanillaCritical() {
        return vanillaCritical;
    }

    public boolean isCriticalHit() {
        return critical;
    }

    public void setCriticalHit(boolean critical) {
        this.critical = critical;
    }

    public float getDamageModifier() {
        return damageModifier;
    }
}
