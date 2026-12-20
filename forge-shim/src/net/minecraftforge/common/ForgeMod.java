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
package net.minecraftforge.common;

/**
 * 形状桩 (shape stub) for Forge's built-in {@code ForgeMod} mod class.
 *
 * <p>Real Forge 1.21.1 registers built-in fluid types, attributes, loot condition types, recipe
 * serializers and holder-set types here through {@code DeferredRegister}, and exposes the singleton
 * via {@link #getInstance()}. Puzzle does not mirror that registry bootstrap: the members below
 * exist only so references compile. The accessors return {@code null} / a static placeholder and are
 * <em>not</em> bridged to any live registry.</p>
 */
public final class ForgeMod {

    /** Built-in Forge mod id. */
    public static final String MODID = "forge";

    private static final ForgeMod INSTANCE = new ForgeMod();

    private ForgeMod() {
    }

    /** Shape stub: real Forge returns the singleton mod instance; a static placeholder is kept. */
    public static ForgeMod getInstance() {
        return INSTANCE;
    }

    /**
     * Shape stub: real Forge exposes the built-in fluid type registry through this accessor.
     * Not bridged in Puzzle; always {@code null}.
     */
    public static Object getFluidTypeRegistry() {
        return null;
    }
}
