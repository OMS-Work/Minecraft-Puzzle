/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common;

import java.util.Set;

import net.minecraft.world.effect.MobEffect;

/** A named family of mob effects that one item can remove at once. */
public class EffectCure {

    private final String name;
    private final Set<MobEffect> effects;

    public EffectCure(String name, Set<MobEffect> effects) {
        this.name = name;
        this.effects = effects;
    }

    public String getName() {
        return name;
    }

    public Set<MobEffect> getEffects() {
        return effects;
    }
}
