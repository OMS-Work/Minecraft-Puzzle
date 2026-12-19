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
