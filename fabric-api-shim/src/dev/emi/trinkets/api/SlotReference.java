/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.emi.trinkets.api;

/** Reference to one concrete trinket slot inside a living entity. */
public record SlotReference(TrinketInventory inventory, int index) {
}
