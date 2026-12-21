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

import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;

import java.util.function.Supplier;

/** Adapter for the vendored upstream Mixin engine (sponge-mixin-0.8.7 plus mixinextras-fabric-0.4.1). */
public final class UpstreamMixinEngine implements IMixinEngine {

    private final Supplier<IMixinTransformer> transformerSupplier;

    public UpstreamMixinEngine(Supplier<IMixinTransformer> transformerSupplier) {
        this.transformerSupplier = transformerSupplier != null ? transformerSupplier : () -> null;
    }

    @Override
    public String name() {
        return "upstream";
    }

    @Override
    public String version() {
        try {
            return MixinEnvironment.getDefaultEnvironment().getVersion();
        } catch (Throwable ignored) {
            return "unknown";
        }
    }

    @Override
    public boolean available() {
        try {
            Class.forName("org.spongepowered.asm.mixin.MixinEnvironment", false,
                    UpstreamMixinEngine.class.getClassLoader());
            return transformerSupplier.get() != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    @Override
    public boolean isEnabled() {
        return !"false".equalsIgnoreCase(System.getProperty("puzzle.mixins.apply", "true"));
    }

    @Override
    public byte[] transformClassBytes(String name, byte[] bytes) {
        IMixinTransformer transformer = transformerSupplier.get();
        if (transformer == null || bytes == null) {
            return bytes;
        }
        try {
            return transformer.transformClassBytes(name, name, bytes);
        } catch (Throwable t) {
            // Propagate the original Throwable so MixinTransformer's retry / quarantine / attribution
            // logic sees exactly what upstream Mixin threw (unchanged legacy behaviour).
            throw sneakyThrow(t);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends Throwable> RuntimeException sneakyThrow(Throwable t) throws T {
        throw (T) t;
    }

    @Override
    public byte[] generateClass(String name) {
        IMixinTransformer transformer = transformerSupplier.get();
        if (transformer == null) {
            return null;
        }
        try {
            return transformer.generateClass(MixinEnvironment.getDefaultEnvironment(), name);
        } catch (Throwable ignored) {
            return null;
        }
    }
}
