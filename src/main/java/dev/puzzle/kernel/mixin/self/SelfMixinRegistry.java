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
package dev.puzzle.kernel.mixin.self;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Process-wide registry of descriptors pending for the self-owned native injector.
 *
 * <p>Descriptors are registered by the conformance / gate probes (parsed from compiled mixin
 * classes through {@link SelfMixinScanner}, or built directly by the offline harness). The
 * injector looks up descriptors per target class at transform time. The registry is thread-safe:
 * class loading transforms classes concurrently.</p>
 *
 * <p>Experimental fallback only; the default production engine remains the vendored upstream
 * Mixin (ADR-0002). This registry does not replace any legacy {@code dev.puzzle.mixin} wiring.</p>
 */
public final class SelfMixinRegistry {

    private static final List<SelfMixinDescriptor> DESCRIPTORS = new CopyOnWriteArrayList<>();

    private SelfMixinRegistry() {
    }

    /** Registers one descriptor. */
    public static void register(SelfMixinDescriptor descriptor) {
        DESCRIPTORS.add(descriptor);
    }

    /** Returns every descriptor targeting {@code binaryName} (empty when none registered). */
    public static List<SelfMixinDescriptor> forTarget(String binaryName) {
        List<SelfMixinDescriptor> out = new ArrayList<>();
        for (SelfMixinDescriptor descriptor : DESCRIPTORS) {
            if (descriptor.targetBinaryName().equals(binaryName)) {
                out.add(descriptor);
            }
        }
        return out;
    }

    /** True when at least one descriptor targets {@code binaryName}. */
    public static boolean hasDescriptorFor(String binaryName) {
        for (SelfMixinDescriptor descriptor : DESCRIPTORS) {
            if (descriptor.targetBinaryName().equals(binaryName)) {
                return true;
            }
        }
        return false;
    }

    /** True when any descriptor is registered at all. */
    public static boolean hasAnyDescriptor() {
        return !DESCRIPTORS.isEmpty();
    }

    /** Registered descriptor count (gate evidence). */
    public static int size() {
        return DESCRIPTORS.size();
    }

    /** Removes every descriptor; probe-only helper. */
    public static void clear() {
        DESCRIPTORS.clear();
    }
}
