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
 * Forge 系事件优先级（重构方案 §3.5 / §4.1-5）：声明顺序即分发顺序，
 * {@link #HIGHEST} 最先执行、{@link #MONITOR} 最后执行，与 Forge EventBus 的
 * {@code EventPriority} 枚举顺序一致。
 *
 * <p>{@link #weight()} 给出与 {@link EventBus} 整数优先级字段互通的权重：
 * 数值越大越先执行（HIGHEST=200 → MONITOR=-300）。</p>
 */
public enum EventPriority {

    HIGHEST(200),
    HIGH(100),
    NORMAL(0),
    LOW(-100),
    LOWEST(-200),
    MONITOR(-300);

    private final int weight;

    EventPriority(int weight) {
        this.weight = weight;
    }

    /** Integer priority understood by {@link EventBus}: larger runs first. */
    public int weight() {
        return weight;
    }

    /** Map an integer priority to the nearest declared priority (ties resolve to the earlier one). */
    public static EventPriority nearest(int weight) {
        EventPriority best = NORMAL;
        int bestDistance = Integer.MAX_VALUE;
        for (EventPriority priority : values()) {
            int distance = Math.abs(priority.weight - weight);
            if (distance < bestDistance) {
                best = priority;
                bestDistance = distance;
            }
        }
        return best;
    }
}