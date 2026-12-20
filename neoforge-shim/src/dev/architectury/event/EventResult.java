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

import net.minecraft.world.InteractionResult;

/**
 * Architectury event result: whether further evaluation is interrupted, plus an optional tri-state
 * value ({@code true} / {@code false} / {@code null} = default).
 *
 * <p>Immutable; factories mirror Architectury 13.x {@code dev.architectury.event.EventResult}.
 * {@link #asMinecraft()} maps the result onto the vanilla {@link InteractionResult} the same way
 * Architectury does: no interruption → {@code PASS}; interrupted with a null value → {@code PASS};
 * interrupted true → {@code CONSUME}; interrupted false → {@code FAIL}.</p>
 */
public final class EventResult {

    private static final EventResult PASS = new EventResult(false, null);
    private static final EventResult INTERRUPT_TRUE = new EventResult(true, Boolean.TRUE);
    private static final EventResult INTERRUPT_DEFAULT = new EventResult(true, null);
    private static final EventResult INTERRUPT_FALSE = new EventResult(true, Boolean.FALSE);

    private final boolean interruptsFurtherEvaluation;
    private final Boolean value;

    private EventResult(boolean interruptsFurtherEvaluation, Boolean value) {
        this.interruptsFurtherEvaluation = interruptsFurtherEvaluation;
        this.value = value;
    }

    /** Pass through: do not interrupt, carry no value. */
    public static EventResult pass() {
        return PASS;
    }

    /** Interrupt further evaluation with the given tri-state value. */
    public static EventResult interrupt(Boolean value) {
        if (value == null) {
            return INTERRUPT_DEFAULT;
        }
        return value ? INTERRUPT_TRUE : INTERRUPT_FALSE;
    }

    /** Interrupt with a {@code true} value. */
    public static EventResult interruptTrue() {
        return INTERRUPT_TRUE;
    }

    /** Interrupt with a {@code null} (default) value. */
    public static EventResult interruptDefault() {
        return INTERRUPT_DEFAULT;
    }

    /** Interrupt with a {@code false} value. */
    public static EventResult interruptFalse() {
        return INTERRUPT_FALSE;
    }

    /** Whether this result stops further event evaluation. */
    public boolean interruptsFurtherEvaluation() {
        return interruptsFurtherEvaluation;
    }

    /** Tri-state value, or {@code null} when the result carries no value. */
    public Boolean value() {
        return value;
    }

    /** Whether the carried value is absent. */
    public boolean isEmpty() {
        return value == null;
    }

    /** Whether the carried value is present. */
    public boolean isPresent() {
        return value != null;
    }

    /** Whether the carried value is {@code true}. */
    public boolean isTrue() {
        return Boolean.TRUE.equals(value);
    }

    /** Whether the carried value is {@code false}. */
    public boolean isFalse() {
        return Boolean.FALSE.equals(value);
    }

    /** Map onto the vanilla interaction result used by Architectury's Forge bridge. */
    public InteractionResult asMinecraft() {
        if (!interruptsFurtherEvaluation || value == null) {
            return InteractionResult.PASS;
        }
        return value ? InteractionResult.CONSUME : InteractionResult.FAIL;
    }
}
