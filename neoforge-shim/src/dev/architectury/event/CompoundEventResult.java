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
package dev.architectury.event;

import net.minecraft.world.InteractionResultHolder;

/**
 * Architectury compound event result: an {@link EventResult} plus an attached object.
 *
 * <p>Shape follows Architectury 13.x {@code dev.architectury.event.CompoundEventResult}.</p>
 *
 * @param <T> attached object type
 */
public class CompoundEventResult<T> {

    private final EventResult result;
    private final T object;

    private CompoundEventResult(EventResult result, T object) {
        this.result = result;
        this.object = object;
    }

    /** Pass through with no attached object. */
    public static <T> CompoundEventResult<T> pass() {
        return new CompoundEventResult<>(EventResult.pass(), null);
    }

    /** Interrupt with the given tri-state value and attached object. */
    public static <T> CompoundEventResult<T> interrupt(Boolean value, T object) {
        return new CompoundEventResult<>(EventResult.interrupt(value), object);
    }

    /** Interrupt with a {@code true} value and attached object. */
    public static <T> CompoundEventResult<T> interruptTrue(T object) {
        return interrupt(Boolean.TRUE, object);
    }

    /** Interrupt with a {@code null} (default) value and attached object. */
    public static <T> CompoundEventResult<T> interruptDefault(T object) {
        return interrupt(null, object);
    }

    /** Interrupt with a {@code false} value and attached object. */
    public static <T> CompoundEventResult<T> interruptFalse(T object) {
        return interrupt(Boolean.FALSE, object);
    }

    /** Whether evaluation is interrupted. */
    public boolean interruptsFurtherEvaluation() {
        return result.interruptsFurtherEvaluation();
    }

    /** Tri-state value, or {@code null} when absent. */
    public Boolean value() {
        return result.value();
    }

    /** Whether the carried value is absent. */
    public boolean isEmpty() {
        return result.isEmpty();
    }

    /** Whether the carried value is present. */
    public boolean isPresent() {
        return result.isPresent();
    }

    /** Whether the carried value is {@code true}. */
    public boolean isTrue() {
        return result.isTrue();
    }

    /** Whether the carried value is {@code false}. */
    public boolean isFalse() {
        return result.isFalse();
    }

    /** The wrapped event result. */
    public EventResult result() {
        return result;
    }

    /** The attached object, or {@code null}. */
    public T object() {
        return object;
    }

    /** Map onto the vanilla {@link InteractionResultHolder} used by Architectury's Forge bridge. */
    public InteractionResultHolder<T> asMinecraft() {
        return new InteractionResultHolder<>(result.asMinecraft(), object);
    }
}
