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
