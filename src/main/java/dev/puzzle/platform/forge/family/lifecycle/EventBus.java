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

import java.lang.annotation.Annotation;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** 平台事件总线（重构方案 §3.5 / §4.1-5）：登记订阅者/处理器，携带优先级与可取消标记； 总线冻结后拒绝新登记，已登记的处理器仍可继续分发。 */
public final class EventBus {

    /** Annotations recognised as event-handler markers (family + Forge + NeoForge). */
    private static final Set<String> SUBSCRIBE_ANNOTATIONS = Set.of(
            Subscribe.class.getName(),
            "net.minecraftforge.eventbus.api.SubscribeEvent",
            "net.neoforged.bus.api.SubscribeEvent");

    /** One registered handler. */
    public record Handler(Object subscriber, String eventType, int priority, boolean receiveCancelled, Method method) {
        public Handler {
            Objects.requireNonNull(subscriber, "subscriber");
            Objects.requireNonNull(eventType, "eventType");
        }

        /** Programmatic handler (no annotated method). */
        public Handler(Object subscriber, String eventType, int priority, boolean receiveCancelled) {
            this(subscriber, eventType, priority, receiveCancelled, null);
        }

        /** Whether this handler dispatches to an annotated {@link #method()}. */
        public boolean reflective() {
            return method != null;
        }
    }

    private final BusKind kind;
    private final Map<String, List<Handler>> handlers = new LinkedHashMap<>();
    private final List<Handler> registrationOrder = new ArrayList<>();
    private volatile boolean frozen;
    private volatile BiConsumer<Handler, Throwable> exceptionHandler;

    public EventBus(BusKind kind) {
        this.kind = Objects.requireNonNull(kind, "kind");
    }

    /** Which bus this is. */
    public BusKind kind() {
        return kind;
    }

    /** Install a listener-exception handler called when a handler throws during #post(Event). */
    public void setExceptionHandler(BiConsumer<Handler, Throwable> handler) {
        this.exceptionHandler = handler;
    }

    /** Register a handler. Throws {@link IllegalStateException} once the bus is frozen. */
    public synchronized void register(Object subscriber, String eventType, int priority,
                                      boolean receiveCancelled) {
        Objects.requireNonNull(subscriber, "subscriber");
        Objects.requireNonNull(eventType, "eventType");
        add(new Handler(subscriber, eventType, priority, receiveCancelled));
    }

    /** Register a default-priority handler that does not receive cancelled events. */
    public synchronized void register(Object subscriber, String eventType) {
        register(subscriber, eventType, EventPriority.NORMAL.weight(), false);
    }

    private void add(Handler handler) {
        if (frozen) {
            throw new IllegalStateException(kind + " bus is frozen; no new handlers may be registered");
        }
        handlers.computeIfAbsent(handler.eventType(), k -> new ArrayList<>()).add(handler);
        registrationOrder.add(handler);
    }

    /** Reflectively register every single-parameter method of subscriber's class hierarchy annotated with Subscribe or the Forge / NeoForge SubscribeEvent annotation. */
    public synchronized int registerAnnotated(Object subscriber) {
        Objects.requireNonNull(subscriber, "subscriber");
        ensureOpen();
        return scanAnnotated(subscriber.getClass(), subscriber, false);
    }

    /** Reflectively register the static annotated methods of a subscriber holder class (Forge's EventBusSubscriber pattern). */
    public synchronized int registerAnnotatedClass(Class<?> holder) {
        Objects.requireNonNull(holder, "holder");
        ensureOpen();
        return scanAnnotated(holder, holder, true);
    }

    private void ensureOpen() {
        if (frozen) {
            throw new IllegalStateException(kind + " bus is frozen; no new handlers may be registered");
        }
    }

    private int scanAnnotated(Class<?> type, Object subscriber, boolean staticOnly) {
        List<Handler> collected = new ArrayList<>();
        for (Class<?> current = type; current != null && current != Object.class;
             current = current.getSuperclass()) {
            for (Method method : current.getDeclaredMethods()) {
                if (method.isSynthetic() || method.isBridge() || method.getParameterCount() != 1) {
                    continue;
                }
                if (staticOnly && !Modifier.isStatic(method.getModifiers())) {
                    continue;
                }
                if (!staticOnly && Modifier.isStatic(method.getModifiers())) {
                    continue; // static handlers are registered through registerAnnotatedClass(Class)
                }
                Annotation annotation = subscribeAnnotation(method);
                if (annotation == null) {
                    continue;
                }
                Class<?> eventType = method.getParameterTypes()[0];
                if (eventType == Object.class) {
                    continue; // an Object parameter would swallow every event; Forge rejects it too
                }
                try {
                    method.setAccessible(true);
                } catch (RuntimeException ignored) {
                    // invoke will report the access failure when the handler fires
                }
                collected.add(new Handler(subscriber, eventType.getName(), priorityOf(annotation),
                        receiveCancelledOf(annotation), method));
            }
        }
        for (Handler handler : collected) {
            add(handler);
        }
        return collected.size();
    }

    private static Annotation subscribeAnnotation(Method method) {
        for (Annotation annotation : method.getDeclaredAnnotations()) {
            if (SUBSCRIBE_ANNOTATIONS.contains(annotation.annotationType().getName())) {
                return annotation;
            }
        }
        return null;
    }

    private static int priorityOf(Annotation annotation) {
        try {
            Method accessor = annotation.annotationType().getMethod("priority");
            Object value = accessor.invoke(annotation);
            if (value instanceof Number number) {
                return number.intValue();
            }
            if (value instanceof Enum<?> constant) {
                try {
                    return EventPriority.valueOf(constant.name()).weight();
                } catch (IllegalArgumentException ignored) {
                    EventPriority[] values = EventPriority.values();
                    int ordinal = constant.ordinal();
                    return values[Math.min(ordinal, values.length - 1)].weight();
                }
            }
        } catch (Throwable ignored) {
            // annotation without a priority attribute -> NORMAL
        }
        return EventPriority.NORMAL.weight();
    }

    private static boolean receiveCancelledOf(Annotation annotation) {
        for (String name : new String[] {"receiveCancelled", "receiveCanceled"}) {
            try {
                Method accessor = annotation.annotationType().getMethod(name);
                Object value = accessor.invoke(annotation);
                if (value instanceof Boolean flag) {
                    return flag;
                }
            } catch (Throwable ignored) {
                // try the next spelling
            }
        }
        return false;
    }

    /** Handlers subscribed to the given event type (immutable snapshot, registration order). */
    public synchronized List<Handler> handlersFor(String eventType) {
        List<Handler> list = handlers.get(eventType);
        return list == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(list));
    }

    /** Total registered handlers across every event type. */
    public synchronized int size() {
        return registrationOrder.size();
    }

    /** Remove every handler owned by the given subscriber (identity comparison). */
    public synchronized int unregister(Object subscriber) {
        if (subscriber == null) {
            return 0;
        }
        int before = registrationOrder.size();
        registrationOrder.removeIf(handler -> handler.subscriber() == subscriber);
        handlers.clear();
        for (Handler handler : registrationOrder) {
            handlers.computeIfAbsent(handler.eventType(), k -> new ArrayList<>()).add(handler);
        }
        return before - registrationOrder.size();
    }

    /** Dispatch an event to every matching handler and return whether it ended up canceled. */
    public boolean post(Event event) {
        Objects.requireNonNull(event, "event");
        Set<String> typeNames = hierarchyNames(event.getClass());
        List<Handler> candidates = new ArrayList<>();
        synchronized (this) {
            for (Handler handler : registrationOrder) {
                if (typeNames.contains(handler.eventType())) {
                    candidates.add(handler);
                }
            }
        }
        // List.sort is stable: equal priorities keep registration order.
        candidates.sort((left, right) -> Integer.compare(right.priority(), left.priority()));
        for (Handler handler : candidates) {
            if (event.isCanceled() && !handler.receiveCancelled()) {
                continue;
            }
            try {
                invoke(handler, event);
            } catch (Throwable failure) {
                reportFailure(handler, failure);
            }
        }
        return event.isCanceled();
    }

    private static void invoke(Handler handler, Event event) throws Throwable {
        Method method = handler.method();
        if (method != null) {
            try {
                method.invoke(handler.subscriber(), event);
            } catch (InvocationTargetException wrapped) {
                throw wrapped.getCause() != null ? wrapped.getCause() : wrapped;
            }
            return;
        }
        if (handler.subscriber() instanceof Consumer<?> consumer) {
            @SuppressWarnings("unchecked")
            Consumer<Event> typed = (Consumer<Event>) consumer;
            typed.accept(event);
            return;
        }
        throw new IllegalArgumentException("handler for " + handler.eventType()
                + " has neither an annotated method nor a java.util.function.Consumer subscriber");
    }

    private void reportFailure(Handler handler, Throwable failure) {
        BiConsumer<Handler, Throwable> installed = exceptionHandler;
        if (installed != null) {
            try {
                installed.accept(handler, failure);
            } catch (Throwable ignored) {
                // an exception handler must never break dispatch
            }
            return;
        }
        System.out.println("[Puzzle] family event handler failed for " + handler.eventType()
                + " (" + handler.subscriber() + "): " + failure);
        if (System.getProperty("puzzle.debug.events") != null) {
            failure.printStackTrace(System.out);
        }
    }

    /** Fully-qualified names and simple names of the event's class hierarchy (classes + interfaces). */
    private static Set<String> hierarchyNames(Class<?> type) {
        Set<String> names = new LinkedHashSet<>();
        Set<Class<?>> visited = new LinkedHashSet<>();
        collectTypeNames(type, names, visited);
        return names;
    }

    private static void collectTypeNames(Class<?> type, Set<String> names, Set<Class<?>> visited) {
        if (type == null || type == Object.class || !visited.add(type)) {
            return;
        }
        names.add(type.getName());
        names.add(type.getSimpleName());
        collectTypeNames(type.getSuperclass(), names, visited);
        for (Class<?> iface : type.getInterfaces()) {
            collectTypeNames(iface, names, visited);
        }
    }

    /** Freeze the bus: no further registrations are accepted. */
    public synchronized void freeze() {
        frozen = true;
    }

    public synchronized boolean isFrozen() {
        return frozen;
    }
}