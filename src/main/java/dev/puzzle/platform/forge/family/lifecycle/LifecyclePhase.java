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

/**
 * Forge 系 mod 生命周期阶段（重构方案 §3.5）：FML 阶段经 mod bus 生命周期事件驱动。
 * 声明顺序即时序契约，与内核状态机
 * {@code discover → construct → register → init → setup → complete} 对齐。
 */
public enum LifecyclePhase {

    /** Mod construction: {@code @Mod} classes instantiated, field injection begins. */
    CONSTRUCT,
    /** Registry window: RegisterEvent / DeferredRegister batches flush into registries. */
    REGISTRY,
    /** Common load: shared setup after registry registration. */
    LOAD,
    /** Client/server setup: side-specific setup before entering the game loop. */
    SETUP,
    /** Registry frozen; no further staged writes are accepted. */
    COMPLETE;

    /** Numeric order key; declaration order is the contract. */
    public int order() {
        return ordinal();
    }

    /** Whether this phase runs after the given phase. */
    public boolean isAfter(LifecyclePhase other) {
        return ordinal() > other.ordinal();
    }
}
