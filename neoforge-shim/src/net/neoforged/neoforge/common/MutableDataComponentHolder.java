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
package net.neoforged.neoforge.common;

import net.minecraft.core.component.DataComponentHolder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;

import java.util.function.BiFunction;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/** Data component holder that allows mutation. */
public interface MutableDataComponentHolder extends DataComponentHolder {

    <T> T set(DataComponentType<? super T> type, T value);

    default <T> T set(Supplier<? extends DataComponentType<? super T>> type, T value) {
        return set(type.get(), value);
    }

    default <T, U> T update(DataComponentType<T> type, T defaultValue, U updateValue,
                            BiFunction<T, U, T> remappingFunction) {
        T current = get(type);
        if (current == null) {
            current = defaultValue;
        }
        T newValue = remappingFunction.apply(current, updateValue);
        if (newValue == null) {
            if (current != null) {
                remove(type);
            }
            return current;
        }
        set(type, newValue);
        return newValue;
    }

    default <T, U> T update(Supplier<? extends DataComponentType<T>> type, T defaultValue, U updateValue,
                            BiFunction<T, U, T> remappingFunction) {
        return update(type.get(), defaultValue, updateValue, remappingFunction);
    }

    default <T> T update(DataComponentType<T> type, T defaultValue, UnaryOperator<T> operator) {
        return update(type, defaultValue, null, (current, ignored) -> operator.apply(current));
    }

    default <T> T update(Supplier<? extends DataComponentType<T>> type, T defaultValue, UnaryOperator<T> operator) {
        return update(type.get(), defaultValue, operator);
    }

    <T> T remove(DataComponentType<? extends T> type);

    default <T> T remove(Supplier<? extends DataComponentType<? extends T>> type) {
        return remove(type.get());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    default void copyFrom(DataComponentHolder holder, DataComponentType<?>... types) {
        for (DataComponentType type : types) {
            copyFrom(type, holder);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    default void copyFrom(DataComponentHolder holder, Supplier<? extends DataComponentType<?>>... types) {
        for (Supplier<? extends DataComponentType<?>> type : types) {
            copyFrom(type.get(), holder);
        }
    }

    private <T> void copyFrom(DataComponentType<T> type, DataComponentHolder holder) {
        T value = holder.get(type);
        if (value == null) {
            remove(type);
        } else {
            set(type, value);
        }
    }

    void applyComponents(DataComponentPatch patch);

    void applyComponents(DataComponentMap components);
}
