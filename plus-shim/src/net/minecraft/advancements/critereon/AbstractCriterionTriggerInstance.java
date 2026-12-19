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
