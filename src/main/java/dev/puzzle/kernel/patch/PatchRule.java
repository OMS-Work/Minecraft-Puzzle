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
package dev.puzzle.kernel.patch;

import dev.puzzle.kernel.ClassTransformer;
import dev.puzzle.kernel.TransformStage;

import java.util.List;
import java.util.Objects;

/**
 * A declarative patch rule (forge-block refactor plan §3.3 / §4.3): a named, versioned, attributable
 * bytecode patch that targets one or more classes and declares which synthetic members it provides.
 * Every rule is bound to a concrete {@link ClassTransformer}; {@link #transformer()} exposes that
 * transformer tagged with the rule's id/version so the pipeline attribution report states exactly
 * which rule changed a class.
 */
public final class PatchRule {

    private final String id;
    private final String version;
    private final String mcVersion;
    private final TransformStage stage;
    private final int priority;
    private final String description;
    private final List<ProvidedMember> provides;
    private final ClassTransformer delegate;
    private final ClassTransformer tagged;

    public PatchRule(String id, String version, String mcVersion, TransformStage stage, int priority,
                     String description, List<ProvidedMember> provides, ClassTransformer delegate) {
        this.id = Objects.requireNonNull(id, "id");
        this.version = Objects.requireNonNull(version, "version");
        this.mcVersion = mcVersion == null ? "" : mcVersion;
        this.stage = stage == null ? TransformStage.PATCH : stage;
        this.priority = priority;
        this.description = description == null ? "" : description;
        this.provides = List.copyOf(provides);
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.tagged = new RuleTransformer();
    }

    /** Convenience factory for a PATCH-stage rule at default priority. */
    public static PatchRule of(String id, String version, String mcVersion, String description,
                               List<ProvidedMember> provides, ClassTransformer delegate) {
        return new PatchRule(id, version, mcVersion, TransformStage.PATCH, 0, description, provides, delegate);
    }

    public String id() {
        return id;
    }

    public String version() {
        return version;
    }

    public String mcVersion() {
        return mcVersion;
    }

    public TransformStage stage() {
        return stage;
    }

    public int priority() {
        return priority;
    }

    public String description() {
        return description;
    }

    public List<ProvidedMember> provides() {
        return provides;
    }

    /** {@code id@version} — stable rule coordinate used in reports. */
    public String coordinate() {
        return id + "@" + version;
    }

    /** Pipeline entry for this rule: attributed as {@code patch:<id>@<version>}. */
    public ClassTransformer transformer() {
        return tagged;
    }

    /** The raw patch implementation without rule tagging. */
    public ClassTransformer delegate() {
        return delegate;
    }

    boolean provides(String kind, String owner, String name, String desc) {
        for (ProvidedMember member : provides) {
            if (member.matches(kind, owner, name, desc)) {
                return true;
            }
        }
        return false;
    }

    private final class RuleTransformer implements ClassTransformer {

        @Override
        public TransformStage stage() {
            return stage;
        }

        @Override
        public int priority() {
            return priority;
        }

        @Override
        public String owner() {
            return "patch:" + id + "@" + version;
        }

        @Override
        public String name() {
            return id;
        }

        @Override
        public boolean appliesTo(String name) {
            return delegate.appliesTo(name);
        }

        @Override
        public byte[] transform(String name, byte[] bytes) {
            return delegate.transform(name, bytes);
        }

        @Override
        public String toString() {
            return "PatchRule[" + coordinate() + "]";
        }
    }
}
