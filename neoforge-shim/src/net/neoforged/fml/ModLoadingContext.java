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
package net.neoforged.fml;

/** Minimal ModLoadingContext used by mods for container lookups. */
public final class ModLoadingContext {

    private static final ModLoadingContext INSTANCE = new ModLoadingContext();
    private static net.neoforged.fml.ModContainer active;

    public static ModLoadingContext get() {
        return INSTANCE;
    }

    public static void setActiveContainer(net.neoforged.fml.ModContainer container) {
        active = container;
    }

    public String getActiveNamespace() {
        return active != null && active.getModId() != null ? active.getModId() : "minecraft";
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public <T> void registerExtensionPoint(Class<T> type, java.util.function.Supplier<? extends T> supplier) {
        if (active != null && type != null && supplier != null) {
            active.registerExtensionPoint((Class) type, (java.util.function.Supplier) supplier);
        }
    }

    @SuppressWarnings("unchecked")
    public <T> java.util.Optional<T> getCustomExtension(Class<T> type) {
        return active != null ? active.getCustomExtension(type) : java.util.Optional.empty();
    }

    public net.neoforged.fml.ModContainer getActiveContainer() {
        return active != null ? active : new net.neoforged.fml.ModContainer("puzzle");
    }
}
