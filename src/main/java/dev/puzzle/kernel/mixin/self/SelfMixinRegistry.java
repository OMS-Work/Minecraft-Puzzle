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
