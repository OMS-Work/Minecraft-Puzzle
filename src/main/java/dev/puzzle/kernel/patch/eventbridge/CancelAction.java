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
package dev.puzzle.kernel.patch.eventbridge;

/**
 * Fixed return value emitted when a cancellable event bridge reports the event canceled.
 *
 * <p>Only fixed, stack-safe returns are supported in the first batch: a void {@code RETURN},
 * {@code false}, {@code null}, or a single static-field constant (e.g. {@code InteractionResult.FAIL}).
 * Replacing a parameter or writing back to a local is a later extension; the engine deliberately
 * does not allocate fresh locals (the COMPUTE_FRAMES envelope in this repo cannot add locals).</p>
 */
public final class CancelAction {

    public enum Kind {
        RETURN_VOID, RETURN_FALSE, RETURN_NULL, RETURN_STATIC_FIELD
    }

    private final Kind kind;
    private final String fieldOwner;
    private final String fieldName;
    private final String fieldDesc;

    private CancelAction(Kind kind, String fieldOwner, String fieldName, String fieldDesc) {
        this.kind = kind;
        this.fieldOwner = fieldOwner;
        this.fieldName = fieldName;
        this.fieldDesc = fieldDesc;
    }

    /** Cancel → {@code return;} (void method). */
    public static CancelAction returnVoid() {
        return new CancelAction(Kind.RETURN_VOID, null, null, null);
    }

    /** Cancel → {@code return false;}. */
    public static CancelAction returnFalse() {
        return new CancelAction(Kind.RETURN_FALSE, null, null, null);
    }

    /** Cancel → {@code return null;} (reference method). */
    public static CancelAction returnNull() {
        return new CancelAction(Kind.RETURN_NULL, null, null, null);
    }

    /** Cancel → return the given static field (e.g. {@code net/minecraft/world/InteractionResult#FAIL}). */
    public static CancelAction returnStaticField(String owner, String name, String desc) {
        return new CancelAction(Kind.RETURN_STATIC_FIELD, owner, name, desc);
    }

    public Kind kind() {
        return kind;
    }

    public String fieldOwner() {
        return fieldOwner;
    }

    public String fieldName() {
        return fieldName;
    }

    public String fieldDesc() {
        return fieldDesc;
    }
}
