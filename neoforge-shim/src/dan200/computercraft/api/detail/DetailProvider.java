/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dan200.computercraft.api.detail;

import java.util.Map;

/** ComputerCraft detail provider (optional integration). */
public interface DetailProvider<T> {

    void provideDetails(Map<?, ?> details, T object);
}
