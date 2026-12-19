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
