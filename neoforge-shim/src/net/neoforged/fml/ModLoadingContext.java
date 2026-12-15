/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
