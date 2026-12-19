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
