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

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 平台事件总线骨架（重构方案 §3.5）：登记订阅者/处理器，携带优先级与可取消标记；
 * 总线冻结后拒绝新登记。
 *
 * <p>实际事件反射分发在后续波次接入；本波次只保证登记契约、冻结状态与总线隔离。
 * 处理器按事件类型分组，同类型内按注册顺序保留（优先级排序由分发阶段在后续波次实现）。</p>
 */
public final class EventBus {

    /**
     * One registered handler.
     *
     * @param subscriber   subscriber object (mod instance or static holder)
     * @param eventType    event type token the handler subscribes to
     * @param priority     dispatch priority, lower runs first
     * @param receiveCancelled whether the handler still receives cancelled events
     */
    public record Handler(Object subscriber, String eventType, int priority, boolean receiveCancelled) {
        public Handler {
            Objects.requireNonNull(subscriber, "subscriber");
            Objects.requireNonNull(eventType, "eventType");
        }
    }

    private final BusKind kind;
    private final Map<String, List<Handler>> handlers = new LinkedHashMap<>();
    private boolean frozen;

    public EventBus(BusKind kind) {
        this.kind = Objects.requireNonNull(kind, "kind");
    }

    /** Which bus this is. */
    public BusKind kind() {
        return kind;
    }

    /** Register a handler. Throws {@link IllegalStateException} once the bus is frozen. */
    public synchronized void register(Object subscriber, String eventType, int priority,
                                      boolean receiveCancelled) {
        if (frozen) {
            throw new IllegalStateException(kind + " bus is frozen; no new handlers may be registered");
        }
        handlers.computeIfAbsent(eventType, k -> new ArrayList<>())
                .add(new Handler(subscriber, eventType, priority, receiveCancelled));
    }

    /** Register a default-priority handler that does not receive cancelled events. */
    public synchronized void register(Object subscriber, String eventType) {
        register(subscriber, eventType, 0, false);
    }

    /** Handlers subscribed to the given event type (immutable snapshot). */
    public synchronized List<Handler> handlersFor(String eventType) {
        List<Handler> list = handlers.get(eventType);
        return list == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(list));
    }

    /** Total registered handlers across every event type. */
    public synchronized int size() {
        return handlers.values().stream().mapToInt(List::size).sum();
    }

    /** Freeze the bus: no further registrations are accepted. */
    public synchronized void freeze() {
        frozen = true;
    }

    public synchronized boolean isFrozen() {
        return frozen;
    }
}
