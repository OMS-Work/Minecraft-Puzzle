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