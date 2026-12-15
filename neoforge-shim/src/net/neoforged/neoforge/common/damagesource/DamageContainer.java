/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common.damagesource;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import net.minecraft.world.damagesource.DamageSource;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;

/** Per-hit damage bookkeeping handed to incoming-damage listeners. */
public class DamageContainer {

    public enum Reduction {
        INVULNERABILITY,
        ARMOR,
        ENCHANTMENTS,
        MOB_EFFECTS,
        ABSORPTION,
        INNATE_RESISTANCE
    }

    private final EnumMap<Reduction, List<IReductionFunction>> reductionFunctions = new EnumMap<>(Reduction.class);
    private final EnumMap<Reduction, Float> reductions = new EnumMap<>(Reduction.class);
    private final float originalDamage;
    private final DamageSource source;
    private float newDamage;
    private float blockedDamage;
    private float shieldDamage;
    private int invulnerabilityTicksAfterAttack = 10;

    public DamageContainer(DamageSource source, float originalDamage) {
        this.source = source;
        this.originalDamage = originalDamage;
        this.newDamage = originalDamage;
    }

    public float getOriginalDamage() {
        return originalDamage;
    }

    public DamageSource getSource() {
        return source;
    }

    public void setNewDamage(float newDamage) {
        this.newDamage = newDamage;
    }

    public float getNewDamage() {
        return newDamage;
    }

    public void addModifier(Reduction reduction, IReductionFunction function) {
        reductionFunctions.computeIfAbsent(reduction, key -> new ArrayList<>()).add(function);
        modifyReduction(reduction, getReduction(reduction));
    }

    public float getBlockedDamage() {
        return blockedDamage;
    }

    public float getShieldDamage() {
        return shieldDamage;
    }

    public void setPostAttackInvulnerabilityTicks(int ticks) {
        this.invulnerabilityTicksAfterAttack = ticks;
    }

    public int getPostAttackInvulnerabilityTicks() {
        return invulnerabilityTicksAfterAttack;
    }

    public float getReduction(Reduction reduction) {
        return reductions.getOrDefault(reduction, 0.0F);
    }

    public void setBlockedDamage(LivingShieldBlockEvent event) {
        this.blockedDamage = event == null ? 0.0F : (event.getBlocked() ? newDamage : 0.0F);
        modifyReduction(Reduction.INVULNERABILITY, blockedDamage);
    }

    public void setReduction(Reduction reduction, float amount) {
        modifyReduction(reduction, amount);
    }

    private float modifyReduction(Reduction reduction, float amount) {
        float value = amount;
        for (IReductionFunction function : reductionFunctions.getOrDefault(reduction, List.of())) {
            value = function.modify(this, value);
        }
        reductions.put(reduction, value);
        return value;
    }
}
