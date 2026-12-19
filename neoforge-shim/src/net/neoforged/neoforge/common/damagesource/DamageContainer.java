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
