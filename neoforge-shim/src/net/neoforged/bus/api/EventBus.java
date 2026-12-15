/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.bus.api;

import net.jodah.typetools.TypeResolver;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Minimal synchronous event bus with the NeoForge API shape.
 *
 * <p>The consumer-only {@code addListener} overloads are load-bearing: Registrate (and therefore the
 * entire Create ecosystem) registers its registration/tab callbacks that way, so the event type has to
 * be recovered from the lambda with {@code TypeResolver} — the overloads must not be silent no-ops.</p>
 */
public final class EventBus implements IEventBus {

    private final Map<Class<?>, List<Consumer<?>>> listeners = new ConcurrentHashMap<>();

    private void add(Class<?> type, Consumer<?> listener) {
        listeners.computeIfAbsent(type, k -> new ArrayList<>()).add(listener);
    }

    @Override
    public void register(Object target) {
        scan(target.getClass(), target);
    }

    /** Registers the static {@code @SubscribeEvent} methods of a subscriber class. */
    public void registerStatic(Class<?> subscriber) {
        scan(subscriber, null);
    }

    private void scan(Class<?> type, Object target) {
        for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
            for (Method method : current.getDeclaredMethods()) {
                if (!method.isAnnotationPresent(SubscribeEvent.class) || method.getParameterCount() != 1) {
                    continue;
                }
                if (target == null && !java.lang.reflect.Modifier.isStatic(method.getModifiers())) {
                    continue;
                }
                Class<?> eventType = method.getParameterTypes()[0];
                if (!Event.class.isAssignableFrom(eventType)) {
                    continue;
                }
                method.setAccessible(true);
                if (Boolean.getBoolean("puzzle.debug.events")) {
                    System.out.println("[Puzzle] subscribe " + current.getName() + "#" + method.getName()
                            + " -> " + eventType.getSimpleName());
                }
                Object receiver = target;
                add(eventType, event -> {
                    try {
                        method.invoke(receiver, event);
                    } catch (Throwable t) {
                        System.out.println("[Puzzle] event listener failed: " + (t.getCause() != null ? t.getCause() : t));
                        if (System.getProperty("puzzle.debug.events") != null
                                || System.getProperty("puzzle.debug.registry") != null) {
                            (t.getCause() != null ? t.getCause() : t).printStackTrace(System.out);
                        }
                    }
                });
            }
        }
    }

    @Override
    public void unregister(Object target) {
        // Listeners are held as lambdas; there is no reverse mapping to the owning instance.
    }

    @Override
    public <T extends Event> void addListener(Consumer<T> consumer) {
        addResolved(consumer);
    }

    @Override
    public <T extends Event> void addListener(Class<T> type, Consumer<T> listener) {
        add(type, listener);
    }

    @Override
    public <T extends Event> void addListener(EventPriority priority, Consumer<T> consumer) {
        addResolved(consumer);
    }

    @Override
    public <T extends Event> void addListener(EventPriority priority, Class<T> type, Consumer<T> consumer) {
        add(type, consumer);
    }

    @Override
    public <T extends Event> void addListener(EventPriority priority, boolean receiveCancelled, Consumer<T> consumer) {
        addResolved(consumer);
    }

    @Override
    public <T extends Event> void addListener(EventPriority priority, boolean receiveCancelled, Class<T> type,
                                              Consumer<T> consumer) {
        add(type, consumer);
    }

    @Override
    public <T extends Event> void addListener(boolean receiveCancelled, Consumer<T> consumer) {
        addResolved(consumer);
    }

    @Override
    public <T extends Event> void addListener(boolean receiveCancelled, Class<T> type, Consumer<T> consumer) {
        add(type, consumer);
    }

    private void addResolved(Consumer<?> consumer) {
        Class<?> type = TypeResolver.resolveRawArgument(Consumer.class, consumer.getClass());
        if (type == null || type == Object.class || type == TypeResolver.Unknown.class) {
            System.out.println("[Puzzle] could not resolve the event type of listener " + consumer
                    + "; it will never be called");
            return;
        }
        add(type, consumer);
    }

    /** Debug helper: how many listeners are registered for a concrete event type. */
    public int listenerCount(Class<?> eventType) {
        List<Consumer<?>> found = listeners.get(eventType);
        return found == null ? 0 : found.size();
    }

    @Override
    @SuppressWarnings("unchecked")
    public Event post(Event event) {
        // NeoForge dispatches to listeners registered for the concrete event type AND every
        // superclass up the hierarchy (mods subscribe to the base e.g. TickEvent.ServerTickEvent,
        // while Pre/Post subclasses are what gets posted).
        for (Class<?> type = event.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            for (Consumer<?> listener : listeners.getOrDefault(type, List.of())) {
                try {
                    ((Consumer<Event>) listener).accept(event);
                } catch (Throwable t) {
                    System.out.println("[Puzzle] event listener failed: " + (t.getCause() != null ? t.getCause() : t));
                    if (System.getProperty("puzzle.debug.events") != null
                            || System.getProperty("puzzle.debug.registry") != null) {
                        (t.getCause() != null ? t.getCause() : t).printStackTrace(System.out);
                    }
                }
            }
        }
        return event;
    }

    @Override
    public <T extends Event> T post(EventPriority priority, T event) {
        post(event);
        return event;
    }

    @Override
    public void start() {
    }
}
