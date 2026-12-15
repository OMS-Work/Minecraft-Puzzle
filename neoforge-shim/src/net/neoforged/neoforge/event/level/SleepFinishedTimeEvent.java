/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event.level;

import net.minecraft.world.level.LevelAccessor;
import net.neoforged.bus.api.Event;

/** Fired when all players finished sleeping; allows adding time. */
public class SleepFinishedTimeEvent extends Event {

    private final LevelAccessor level;
    private long newTime;
    private long timeAddition;

    public SleepFinishedTimeEvent(LevelAccessor level, long newTime) {
        this.level = level;
        this.newTime = newTime;
    }

    public LevelAccessor getLevel() {
        return level;
    }

    public long getNewTime() {
        return newTime;
    }

    public boolean setTimeAddition(long timeAddition) {
        this.timeAddition = timeAddition;
        this.newTime += timeAddition;
        return true;
    }
}
