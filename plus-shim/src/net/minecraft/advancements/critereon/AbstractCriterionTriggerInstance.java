/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.minecraft.advancements.critereon;

import net.minecraft.resources.ResourceLocation;

import java.util.Optional;

/**
 * 1.20.1 criterion base class. Minecraft 1.21 removed it and turned
 * {@code CriterionTriggerInstance} into an interface, so mods built for 1.20.1 that extend this
 * class get a thin implementation from Puzzle+ instead of a missing superclass.
 */
public class AbstractCriterionTriggerInstance implements SimpleCriterionTrigger.SimpleInstance {

    protected final ResourceLocation criterion;
    protected final ContextAwarePredicate playerPredicate;

    public AbstractCriterionTriggerInstance(ResourceLocation criterion, ContextAwarePredicate playerPredicate) {
        this.criterion = criterion;
        this.playerPredicate = playerPredicate;
    }

    public ResourceLocation getCriterion() {
        return this.criterion;
    }

    @Override
    public Optional<ContextAwarePredicate> player() {
        return Optional.ofNullable(this.playerPredicate);
    }
}
