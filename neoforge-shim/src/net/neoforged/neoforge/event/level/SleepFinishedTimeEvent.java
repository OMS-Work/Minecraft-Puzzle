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
