/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common.conditions;

public final class ModLoadedCondition implements ICondition {
    private final String modId;

    public ModLoadedCondition(String modId) {
        this.modId = modId;
    }

    public String getModId() {
        return modId;
    }

    @Override
    public boolean test(IContext context) {
        try {
            return net.neoforged.fml.loading.FMLLoader.modIds().contains(modId);
        } catch (Throwable ignored) {
            return false;
        }
    }
}
