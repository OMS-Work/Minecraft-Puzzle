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
package dev.puzzle.kernel.mixin;

import dev.puzzle.kernel.mixin.self.SelfMixinRegistry;
import dev.puzzle.kernel.mixin.self.SelfNativeInjector;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;

import java.lang.reflect.Method;

/**
 * Adapter for the legacy Puzzle orchestration layer (the {@code dev.puzzle.mixin} package:
 * {@code MixinEngine}, {@code PuzzleMixinService}, config quarantine, local-table synthesis).
 *
 * <p>This engine is the experimental fallback only: it keeps the legacy pipeline reachable behind
 * the kernel SPI so the P3 decision gate can compare upstream versus legacy behavior, but it is
 * <em>not</em> the recommended default. Reflection is used on purpose: the kernel must not carry a
 * compile-time dependency on the legacy mixin package, which is scheduled to be migrated out of
 * the kernel-critical path.</p>
 *
 * <p>Round 8 addition: the self-owned native injector ({@link SelfNativeInjector}) is routed
 * first whenever the {@link SelfMixinRegistry} holds a descriptor for the target class; the
 * reflective legacy transformer remains the fallback for everything else. The default production
 * engine stays upstream; this adapter only activates under {@code -Dpuzzle.mixin.engine=self}.</p>
 *
 * <p>Any reflection failure degrades to "unavailable" and the pipeline skips this engine.
 * Transform failures likewise return the original bytes.</p>
 */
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
