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
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/** Synchronous NeoForge event bus with priority, cancellation filtering and owner-aware unregister. */
public final class EventBus implements IEventBus {

    private static final EventPriority[] ORDER = {
            EventPriority.HIGHEST, EventPriority.HIGH, EventPriority.NORMAL,
            EventPriority.LOW, EventPriority.LOWEST
    };

    private static final ClassValue<Class<?>[]> HIERARCHY = new ClassValue<>() {
        @Override
        protected Class<?>[] computeValue(Class<?> type) {
            ArrayList<Class<?>> chain = new ArrayList<>();
            for (Class<?> current = type; current != null && current != Object.class;
                 current = current.getSuperclass()) {
                chain.add(current);
            }
            return chain.toArray(new Class<?>[0]);
        }
    };

    private static final class Listener {
        final boolean receiveCancelled;
        final Consumer<Event> consumer;
        final MethodHandle handle;
        final Object owner;

        Listener(boolean receiveCancelled, Consumer<Event> consumer, MethodHandle handle, Object owner) {
            this.receiveCancelled = receiveCancelled;
            this.consumer = consumer;
            this.handle = handle;
            this.owner = owner;
        }

        void invoke(Event event) {
            try {
                if (handle != null) {
                    handle.invokeExact(event);
                } else {
                    consumer.accept(event);
                }
            } catch (Throwable t) {
                reportListenerFailure(t);
            }
        }
    }

    private static final class Bucket {
        @SuppressWarnings("unchecked")
        final CopyOnWriteArrayList<Listener>[] byPriority = new CopyOnWriteArrayList[EventPriority.values().length];

        Bucket() {
            for (int i = 0; i < byPriority.length; i++) {
                byPriority[i] = new CopyOnWriteArrayList<>();
            }
        }

        boolean isEmpty() {
            for (CopyOnWriteArrayList<Listener> list : byPriority) {
                if (!list.isEmpty()) {
                    return false;
                }
            }
            return true;
        }
    }

    private final Map<Class<?>, Bucket> listeners = new ConcurrentHashMap<>();

    @Override
    public void register(Object target) {
        if (target != null) {
            scan(target.getClass(), target);
        }
    }

    public void registerStatic(Class<?> subscriber) {
        if (subscriber != null) {
            scan(subscriber, null);
        }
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
                Object receiver = target;
                Object owner = target != null ? target : type;
                MethodHandle handle = null;
                Consumer<Event> fallback = null;
                try {
                    MethodHandle raw = MethodHandles.lookup().unreflect(method);
                    if (receiver != null) {
                        raw = raw.bindTo(receiver);
                    }
                    handle = raw.asType(MethodType.methodType(void.class, Event.class));
                } catch (Throwable ignored) {
                    final Method methodRef = method;
                    fallback = event -> {
                        try {
                            methodRef.invoke(receiver, event);
                        } catch (Throwable t) {
                            reportListenerFailure(t);
                        }
                    };
                }
                if (Boolean.getBoolean("puzzle.debug.events")) {
                    System.out.println("[Puzzle] neoforge subscribe " + current.getName() + "#" + method.getName()
                            + " -> " + eventType.getSimpleName());
                }
                add0(eventType, EventPriority.NORMAL, false, fallback, handle, owner);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void add(Class<?> type, EventPriority priority, boolean receiveCancelled,
                     Consumer<?> listener, Object owner) {
        add0(type, priority == null ? EventPriority.NORMAL : priority, receiveCancelled,
                (Consumer<Event>) listener, null, owner);
    }

    private void add0(Class<?> type, EventPriority priority, boolean receiveCancelled,
                      Consumer<Event> consumer, MethodHandle handle, Object owner) {
        Bucket bucket = listeners.computeIfAbsent(type, k -> new Bucket());
        bucket.byPriority[priority.ordinal()].add(
                new Listener(receiveCancelled, consumer, handle, owner));
    }

    private static void reportListenerFailure(Throwable t) {
        Throwable cause = t.getCause() != null ? t.getCause() : t;
        Throwable root = cause;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        System.out.println("[Puzzle] neoforge event listener failed: " + cause
                + (root != cause ? " | root: " + root : ""));
        if (System.getProperty("puzzle.debug.events") != null
                || System.getProperty("puzzle.debug.registry") != null
                || root != cause) {
            root.printStackTrace(System.out);
        }
    }

    @Override
    public void unregister(Object target) {
        if (target == null) {
            return;
        }
        for (Bucket bucket : listeners.values()) {
            for (CopyOnWriteArrayList<Listener> list : bucket.byPriority) {
                list.removeIf(listener -> listener.owner == target);
            }
        }
    }

    @Override
    public <T extends Event> void addListener(Consumer<T> consumer) {
        addResolved(consumer, EventPriority.NORMAL, false);
    }

    @Override
    public <T extends Event> void addListener(Class<T> type, Consumer<T> listener) {
        add(type, EventPriority.NORMAL, false, listener, null);
    }

    @Override
    public <T extends Event> void addListener(EventPriority priority, Consumer<T> consumer) {
        addResolved(consumer, priority, false);
    }

    @Override
    public <T extends Event> void addListener(EventPriority priority, Class<T> type, Consumer<T> consumer) {
        add(type, priority, false, consumer, null);
    }

    @Override
    public <T extends Event> void addListener(EventPriority priority, boolean receiveCancelled, Consumer<T> consumer) {
        addResolved(consumer, priority, receiveCancelled);
    }

    @Override
    public <T extends Event> void addListener(EventPriority priority, boolean receiveCancelled, Class<T> type,
                                              Consumer<T> consumer) {
        add(type, priority, receiveCancelled, consumer, null);
    }

    @Override
    public <T extends Event> void addListener(boolean receiveCancelled, Consumer<T> consumer) {
        addResolved(consumer, EventPriority.NORMAL, receiveCancelled);
    }

    @Override
    public <T extends Event> void addListener(boolean receiveCancelled, Class<T> type, Consumer<T> consumer) {
        add(type, EventPriority.NORMAL, receiveCancelled, consumer, null);
    }

    private void addResolved(Consumer<?> consumer, EventPriority priority, boolean receiveCancelled) {
        Class<?> type = TypeResolver.resolveRawArgument(Consumer.class, consumer.getClass());
        if (type == null || type == Object.class || type == TypeResolver.Unknown.class) {
            System.out.println("[Puzzle] could not resolve the event type of listener " + consumer
                    + "; it will never be called");
            return;
        }
        add(type, priority, receiveCancelled, consumer, null);
    }

    public boolean hasListeners(Class<?> eventType) {
        if (eventType == null) {
            return false;
        }
        for (Class<?> type : HIERARCHY.get(eventType)) {
            Bucket bucket = listeners.get(type);
            if (bucket != null && !bucket.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public int listenerCount(Class<?> eventType) {
        Bucket bucket = listeners.get(eventType);
        if (bucket == null) {
            return 0;
        }
        int total = 0;
        for (CopyOnWriteArrayList<Listener> list : bucket.byPriority) {
            total += list.size();
        }
        return total;
    }

    @Override
    public Event post(Event event) {
        if (event == null) {
            return null;
        }
        Class<?>[] hierarchy = HIERARCHY.get(event.getClass());
        for (EventPriority priority : ORDER) {
            for (Class<?> type : hierarchy) {
                Bucket bucket = listeners.get(type);
                if (bucket == null) {
                    continue;
                }
                for (Listener listener : bucket.byPriority[priority.ordinal()]) {
                    if (!event.isCanceled() || listener.receiveCancelled) {
                        listener.invoke(event);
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