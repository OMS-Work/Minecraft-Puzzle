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
package dev.puzzle.platform.forge.family.lifecycle;

import java.util.Objects;

/**
 * Lifecycle phase transition event posted on the <b>mod bus</b> by
 * {@link DualBus#advanceTo(LifecyclePhase)} after the phase has been advanced.
 *
 * <p>Not cancelable; handlers can read {@link #previous()} and {@link #current()} to drive
 * phase-specific work (for example flushing staged registrations during {@link LifecyclePhase#REGISTRY}).</p>
 */
public final class LifecyclePhaseEvent extends Event {

    private final LifecyclePhase previous;
    private final LifecyclePhase current;

    public LifecyclePhaseEvent(LifecyclePhase previous, LifecyclePhase current) {
        super(false);
        this.previous = Objects.requireNonNull(previous, "previous");
        this.current = Objects.requireNonNull(current, "current");
    }

    public LifecyclePhase previous() {
        return previous;
    }

    public LifecyclePhase current() {
        return current;
    }
}