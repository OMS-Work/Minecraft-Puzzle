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

import org.spongepowered.asm.mixin.transformer.IMixinTransformer;

import java.util.Locale;
import java.util.function.Supplier;

/**
 * Selects the active {@link IMixinEngine} behind the kernel SPI.
 *
 * <p>Selection policy (P3 decision gate):</p>
 * <ul>
 *   <li><b>Default: upstream.</b> Without configuration the kernel sees the vendored sponge-mixin
 *       adapter, matching the recommended "upstream Mixin + MixinExtras, legacy orchestration out
 *       of the compatibility critical path" conclusion.</li>
 *   <li><b>Legacy fallback:</b> setting {@code -Dpuzzle.mixin.engine=self} (aliases
 *       {@code legacy} / {@code experimental} / {@code puzzle}) switches to the
 *       {@link SelfMixinEngine} adapter for the old {@code dev.puzzle.mixin} pipeline.</li>
 * </ul>
 *
 * <p>This selector does not replace any existing production call site. The current boot path still
 * constructs and binds its own transformer; the supplier here resolves that same active
 * transformer reflectively. A future boot wiring step may hand a dedicated upstream transformer in
 * through {@link #bindTransformer(Supplier)} without touching this selection policy.</p>
 */
public final class MixinEngines {

    /** System property choosing the Mixin engine. */
    public static final String PROPERTY = "puzzle.mixin.engine";

    /** Vendor key for the upstream sponge-mixin adapter. */
    public static final String ENGINE_UPSTREAM = "upstream";

    /** Vendor key for the legacy Puzzle orchestration adapter. */
    public static final String ENGINE_SELF = "self";

    private static volatile Supplier<IMixinTransformer> transformerBinding =
            MixinEngines::resolveLegacyTransformer;
    private static volatile IMixinEngine engine;

    private MixinEngines() {
    }

    /** Returns the selected engine, creating it on first use. */
    public static IMixinEngine engine() {
        return select();
    }

    /** Synchronously resolves the configured engine; repeated calls return the same instance. */
    public static synchronized IMixinEngine select() {
        if (engine != null) {
            return engine;
        }
        engine = create(resolveRequested());
        return engine;
    }

    /**
     * Binds a dedicated transformer supplier (future boot wiring). Replacing the binding clears the
     * cached engine so the next selection rebuilds the adapter against the new supplier.
     */
    public static void bindTransformer(Supplier<IMixinTransformer> supplier) {
        transformerBinding = supplier != null ? supplier : MixinEngines::resolveLegacyTransformer;
        engine = null;
    }

    /** Clears the cached engine; test-only helper. */
    public static void resetForTesting() {
        engine = null;
    }

    private static String resolveRequested() {
        String raw = System.getProperty(PROPERTY, ENGINE_UPSTREAM);
        return raw == null ? ENGINE_UPSTREAM : raw.trim().toLowerCase(Locale.ROOT);
    }

    private static IMixinEngine create(String requested) {
        return switch (requested) {
            case ENGINE_SELF, "legacy", "experimental", "puzzle" -> new SelfMixinEngine();
            default -> new UpstreamMixinEngine(transformerBinding);
        };
    }

    /** Reflectively reads the legacy engine's active transformer; {@code null} when unreachable. */
    private static IMixinTransformer resolveLegacyTransformer() {
        try {
            java.lang.reflect.Method current = Class.forName(
                            "dev.puzzle.mixin.MixinEngine", false,
                            MixinEngines.class.getClassLoader())
                    .getMethod("currentTransformer");
            return (IMixinTransformer) current.invoke(null);
        } catch (Throwable ignored) {
            return null;
        }
    }
}
