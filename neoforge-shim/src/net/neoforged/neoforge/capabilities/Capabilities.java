/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.capabilities;

/** Built-in capability tokens. */
public final class Capabilities {

    private Capabilities() {
    }

    public static final class FluidHandler {
        public static final ItemCapability<Object, Void> ITEM = new ItemCapability<>();
        public static final BlockCapability<Object, Void> BLOCK = new BlockCapability<>();
        public static final Object ENTITY = null;
    }

    public static final class EnergyStorage {
        public static final BlockCapability<Object, Void> BLOCK = new BlockCapability<>();
        public static final ItemCapability<Object, Void> ITEM = new ItemCapability<>();
        public static final Object ENTITY = null;
    }

    public static final class ItemHandler {
        public static final ItemCapability<Object, Void> ITEM = new ItemCapability<>();
        public static final BlockCapability<Object, Void> BLOCK = new BlockCapability<>();
        public static final EntityCapability<Object, Void> ENTITY = new EntityCapability<>();
    }
}
