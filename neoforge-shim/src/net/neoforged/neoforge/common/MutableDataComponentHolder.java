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
