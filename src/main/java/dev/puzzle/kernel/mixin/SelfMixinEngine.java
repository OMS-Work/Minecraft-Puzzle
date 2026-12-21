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
package dev.puzzle.kernel.mixin;

import dev.puzzle.kernel.mixin.self.SelfMixinRegistry;
import dev.puzzle.kernel.mixin.self.SelfNativeInjector;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;

import java.lang.reflect.Method;

/** Adapter for the legacy Puzzle orchestration layer (the dev.puzzle.mixin package: MixinEngine, PuzzleMixinService, config quarantine, local-table synthesis). */
public final class SelfMixinEngine implements IMixinEngine {

    /** Legacy engine entry point; referenced by name only to keep the kernel layer decoupled. */
    private static final String LEGACY_ENGINE_CLASS = "dev.puzzle.mixin.MixinEngine";
    /** Legacy settings switch; referenced by name only. */
    private static final String LEGACY_SETTINGS_CLASS = "dev.puzzle.mixin.MixinSettings";

    /** Native injector for descriptors registered through the self registry. */
    private final SelfNativeInjector nativeInjector = new SelfNativeInjector();

    @Override
    public String name() {
        return "self";
    }

    @Override
    public String version() {
        try {
            return MixinEnvironment.getDefaultEnvironment().getVersion();
        } catch (Throwable ignored) {
            return "legacy";
        }
    }

    @Override
    public boolean available() {
        return legacyTransformer() != null || SelfMixinRegistry.hasAnyDescriptor();
    }

    @Override
    public boolean isEnabled() {
        try {
            Method enabled = Class.forName(LEGACY_SETTINGS_CLASS, false, classLoader())
                    .getMethod("enabled");
            return (boolean) enabled.invoke(null);
        } catch (Throwable ignored) {
            // Preserve the historical default: mixins apply unless explicitly disabled.
            return true;
        }
    }

    @Override
    public byte[] transformClassBytes(String name, byte[] bytes) {
        if (bytes == null) {
            return bytes;
        }
        // Native path: descriptors registered for this target are applied by the self-owned
        // injector directly; no legacy transformer or upstream transformer is involved.
        if (SelfMixinRegistry.hasDescriptorFor(name)) {
            return nativeInjector.transformClassBytes(name, bytes);
        }
        IMixinTransformer transformer = legacyTransformer();
        if (transformer == null) {
            return bytes;
        }
        try {
            return transformer.transformClassBytes(name, name, bytes);
        } catch (Throwable t) {
            // Propagate the original Throwable so MixinTransformer keeps its retry / quarantine /
            // attribution handling (same observable behaviour as before the engine SPI).
            throw sneakyThrow(t);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends Throwable> RuntimeException sneakyThrow(Throwable t) throws T {
        throw (T) t;
    }

    @Override
    public byte[] generateClass(String name) {
        if (SelfMixinRegistry.hasDescriptorFor(name)) {
            return nativeInjector.generateClass(name);
        }
        IMixinTransformer transformer = legacyTransformer();
        if (transformer == null) {
            return null;
        }
        try {
            return transformer.generateClass(MixinEnvironment.getDefaultEnvironment(), name);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** Reflectively resolves the legacy engine's active transformer; {@code null} when unreachable. */
    private IMixinTransformer legacyTransformer() {
        try {
            Method current = Class.forName(LEGACY_ENGINE_CLASS, false, classLoader())
                    .getMethod("currentTransformer");
            return (IMixinTransformer) current.invoke(null);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static ClassLoader classLoader() {
        ClassLoader context = Thread.currentThread().getContextClassLoader();
        return context != null ? context : SelfMixinEngine.class.getClassLoader();
    }
}
