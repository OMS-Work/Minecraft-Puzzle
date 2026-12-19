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
package net.neoforged.neoforge.common.conditions;

import com.mojang.serialization.Codec;

/** Registry-ops wrapper used by conditional data loading. */
public class ConditionalOps {

    private final Object registryOps;
    private ICondition.IContext conditionContext;

    public ConditionalOps(Object registryOps) {
        this.registryOps = registryOps;
        this.conditionContext = ICondition.IContext.EMPTY;
    }

    public ConditionalOps(Object registryOps, ICondition.IContext conditionContext) {
        this(registryOps);
        this.conditionContext = conditionContext == null ? ICondition.IContext.EMPTY : conditionContext;
    }

    public ICondition.IContext getConditionContext() {
        return conditionContext;
    }

    public <T> Codec<T> withCondition(Codec<T> codec) {
        return codec;
    }

    public static <T> Codec<T> createConditionalCodec(Codec<T> codec) {
        return codec;
    }

    public static <T> Codec<java.util.List<T>> decodeListWithElementConditions(Codec<T> codec) {
        return codec.listOf();
    }

    public Object getRegistryOps() {
        return registryOps;
    }
}
