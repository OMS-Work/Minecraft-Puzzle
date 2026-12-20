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
