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
package dev.puzzle.kernel.patch;

import java.util.Objects;

/**
 * One symbol a {@link PatchRule} makes available on a target class at runtime (synthetic member
 * injection). The link auditor consults the declared rules so a symbol that vanilla does not ship
 * but a rule injects is reported as {@code patch-rule-covered} instead of an open gap.
 *
 * @param kind  {@code method} or {@code field}; constructors are methods named {@code <init>}
 * @param owner target class in internal form ({@code net/minecraft/client/KeyMapping})
 * @param name  member name ({@code <init>} for constructors, {@code ""} for whole-class stubs)
 * @param desc  JVM descriptor (empty for whole-class provides)
 */
public record ProvidedMember(String kind, String owner, String name, String desc) {

    public ProvidedMember {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(owner, "owner");
        owner = owner.replace('.', '/');
        name = name == null ? "" : name;
        desc = desc == null ? "" : desc;
    }

    public static ProvidedMember method(String owner, String name, String desc) {
        return new ProvidedMember("method", owner, name, desc);
    }

    public static ProvidedMember constructor(String owner, String desc) {
        return new ProvidedMember("method", owner, "<init>", desc);
    }

    public static ProvidedMember field(String owner, String name, String desc) {
        return new ProvidedMember("field", owner, name, desc);
    }

    /** Matches a lookup that may pass the owner dotted or slashed. */
    public boolean matches(String lookupKind, String lookupOwner, String lookupName, String lookupDesc) {
        return kind.equals(lookupKind)
                && owner.equals(lookupOwner.replace('.', '/'))
                && name.equals(lookupName == null ? "" : lookupName)
                && desc.equals(lookupDesc == null ? "" : lookupDesc);
    }

    /** Stable key: {@code kind owner#name desc}. */
    public String key() {
        return kind + " " + owner + "#" + name + " " + desc;
    }
}
