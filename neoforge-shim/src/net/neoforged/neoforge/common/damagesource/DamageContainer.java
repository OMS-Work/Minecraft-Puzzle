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
