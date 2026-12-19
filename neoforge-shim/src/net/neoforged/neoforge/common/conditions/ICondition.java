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

/** NeoForge data condition. */
public interface ICondition {

    com.mojang.serialization.Codec<ICondition> ALWAYS = com.mojang.serialization.Codec.INT.xmap(
            value -> new ICondition() {
                @Override
                public boolean test(IContext context) {
                    return true;
                }
            },
            condition -> 0);
    com.mojang.serialization.Codec<java.util.List<ICondition>> LIST_CODEC =
            com.mojang.serialization.Codec.list(ALWAYS);

    boolean test(IContext context);

    ICondition ALWAYS_TRUE = new ICondition() {
        @Override
        public boolean test(IContext context) {
            return true;
        }
    };

    default com.mojang.serialization.MapCodec<ICondition> codec() {
        return com.mojang.serialization.MapCodec.unit(ALWAYS_TRUE);
    }

    interface IContext {
        IContext EMPTY = new IContext() {
        };
    }
}
