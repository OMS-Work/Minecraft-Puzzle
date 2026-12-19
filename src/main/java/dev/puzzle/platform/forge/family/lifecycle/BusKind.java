/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.platform.forge.family.lifecycle;

/**
 * 双总线语义（重构方案 §3.5 / §4.1-5）：
 *
 * <ul>
 *   <li>{@link #MOD_BUS} 承载 {@code IModBusEvent} 与生命周期阶段事件；</li>
 *   <li>{@link #GAME_BUS} 承载玩法/交互事件（优先级、可取消、有返回值）。</li>
 * </ul>
 *
 * 两条总线可共享底层分发器，但语义互不混用（不变量 I4：内核只发内核生命周期事件，
 * 平台事件总线由适配器自行实现，禁止一元总线硬映射）。
 */
public enum BusKind {

    /** Mod bus: lifecycle events and mod-bus subscribers. */
    MOD_BUS,
    /** Game bus: gameplay/interaction events. */
    GAME_BUS
}
