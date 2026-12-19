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
package net.neoforged.bus.api;

import net.jodah.typetools.TypeResolver;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/** Minimal synchronous event bus with the NeoForge API shape. */
public final class EventBus implements IEventBus {

    private final Map<Class<?>, List<Consumer<?>>> listeners = new ConcurrentHashMap<>();

    private void add(Class<?> type, Consumer<?> listener) {
        listeners.computeIfAbsent(type, k -> new CopyOnWriteArrayList<>()).add(listener);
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
                Consumer<Event> invoker;
                try {
                    MethodHandle handle = MethodHandles.lookup().unreflect(method);
                    if (receiver != null) {
                        handle = handle.bindTo(receiver);
                    }
                    final MethodHandle exact = handle.asType(MethodType.methodType(void.class, Event.class));
                    invoker = event -> {
                        try {
                            exact.invokeExact(event);
                        } catch (Throwable t) {
                            reportListenerFailure(t);
                        }
                    };
                } catch (Throwable ignored) {
                    final Method fallback = method;
                    invoker = event -> {
                        try {
                            fallback.invoke(receiver, event);
                        } catch (Throwable t) {
                            reportListenerFailure(t);
                        }
                    };
                }
                add(eventType, invoker);
            }
        }
    }

    private static void reportListenerFailure(Throwable t) {
        Throwable cause = t.getCause() != null ? t.getCause() : t;
        Throwable root = cause;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        System.out.println("[Puzzle] event listener failed: " + cause
                + (root != cause ? " | root: " + root : ""));
        if (System.getProperty("puzzle.debug.events") != null
                || System.getProperty("puzzle.debug.registry") != null
                || root != cause) {
            root.printStackTrace(System.out);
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

    /**
     * {@code true} when a listener is registered for {@code eventType} or any of its superclasses
     * (stopping before {@link Object}). Lets per-tick bridges skip building events nobody listens to.
     */
    public boolean hasListeners(Class<?> eventType) {
        if (eventType == null) {
            return false;
        }
        for (Class<?> type = eventType; type != null && type != Object.class; type = type.getSuperclass()) {
            List<Consumer<?>> list = listeners.get(type);
            if (list != null && !list.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** Debug helper: how many listeners are registered for a concrete event type. */
    public int listenerCount(Class<?> eventType) {
        List<Consumer<?>> found = listeners.get(eventType);
        return found == null ? 0 : found.size();
    }

    @Override
    @SuppressWarnings("unchecked")
    public Event post(Event event) {
        // NeoForge dispatches to listeners registered for the concrete event type AND every superclass up the hierarchy (mods subscribe to the base e.g.
        for (Class<?> type = event.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            List<Consumer<?>> list = listeners.get(type);
            if (list == null || list.isEmpty()) {
                continue;
            }
            for (Consumer<?> listener : list) {
                try {
                    ((Consumer<Event>) listener).accept(event);
                } catch (Throwable t) {
                    reportListenerFailure(t);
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
