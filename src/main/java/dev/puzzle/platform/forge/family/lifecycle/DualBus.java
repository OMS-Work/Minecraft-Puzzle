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
 * 双总线（重构方案 §4.1-5）：一个 mod bus + 一个 game bus，分别承载生命周期与玩法事件；
 * 冻结语义整体下沉到两条总线。总线之间不互转订阅者（不变量 I4）。
 *
 * <p>当前生命周期阶段由 {@link #advanceTo(LifecyclePhase)} 单向推进；阶段顺序见
 * {@link LifecyclePhase}。每次推进都会在 mod bus 上派发一条 {@link LifecyclePhaseEvent}。</p>
 */
public final class DualBus {

    private final EventBus modBus;
    private final EventBus gameBus;
    private LifecyclePhase phase = LifecyclePhase.CONSTRUCT;

    public DualBus() {
        this.modBus = new EventBus(BusKind.MOD_BUS);
        this.gameBus = new EventBus(BusKind.GAME_BUS);
    }

    /** Mod bus: lifecycle events and mod-bus subscribers. */
    public EventBus modBus() {
        return modBus;
    }

    /** Game bus: gameplay/interaction events. */
    public EventBus gameBus() {
        return gameBus;
    }

    /** Pick the bus for the given kind; semantic routing is explicit (no cross-bus remap). */
    public EventBus bus(BusKind kind) {
        Objects.requireNonNull(kind, "kind");
        return kind == BusKind.MOD_BUS ? modBus : gameBus;
    }

    /** Current lifecycle phase. */
    public synchronized LifecyclePhase phase() {
        return phase;
    }

    /**
     * Advance the lifecycle phase; phases only move forward. After the phase has been switched, a
     * {@link LifecyclePhaseEvent} is posted on the <b>mod bus</b> (never the game bus, invariant I4).
     */
    public void advanceTo(LifecyclePhase next) {
        Objects.requireNonNull(next, "next");
        LifecyclePhase previous;
        synchronized (this) {
            if (!next.isAfter(phase)) {
                throw new IllegalStateException("phase cannot go backward: " + phase + " -> " + next);
            }
            previous = phase;
            phase = next;
        }
        modBus.post(new LifecyclePhaseEvent(previous, next));
    }

    /** Freeze both buses (registry window closed). */
    public void freezeAll() {
        modBus.freeze();
        gameBus.freeze();
    }

    /** Whether both buses are frozen. */
    public boolean allFrozen() {
        return modBus.isFrozen() && gameBus.isFrozen();
    }
}
