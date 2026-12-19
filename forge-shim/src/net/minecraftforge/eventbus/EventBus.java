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
package net.minecraftforge.eventbus;

import net.jodah.typetools.TypeResolver;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.GenericEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.IEventBusInvokeDispatcher;
import net.minecraftforge.eventbus.api.IEventListener;
import net.minecraftforge.eventbus.api.IEventExceptionHandler;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Minimal synchronous event bus with the MinecraftForge 6.x API shape.
 *
 * <p>The consumer-only {@code addListener} overloads recover the event type from the lambda with
 * {@code TypeResolver}, the same way the NeoForge shim bus does, so method references such as
 * {@code bus.addListener(this::onCommonSetup)} reach the right event.</p>
 *
 * <p>Dispatch semantics mirror Forge 6.x: listeners run {@code HIGHEST} → {@code LOWEST} in
 * registration order within a priority; once an event is canceled only listeners registered with
 * {@code receiveCanceled = true} are called; {@code @SubscribeEvent(priority / receiveCanceled)}
 * controls the same fields for annotated methods; {@link #unregister(Object)} removes every
 * listener owned by the given instance (or static subscriber class).</p>
 */
public final class EventBus implements IEventBus {

    private static final EventPriority[] ORDER = {
            EventPriority.HIGHEST, EventPriority.HIGH, EventPriority.NORMAL,
            EventPriority.LOW, EventPriority.LOWEST, EventPriority.MONITOR
    };

    /** Cached concrete-class → superclass chain (Object excluded), same order as the old loop. */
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

    private IEventExceptionHandler exceptionHandler;

    private static final class Listener {
        final EventPriority priority;
        final boolean receiveCanceled;
        final Consumer<Event> consumer;
        final MethodHandle handle;
        final Object owner;
        /** Generic event type filter ({@code null} = no generic filter). */
        final Class<?> genericFilter;

        Listener(EventPriority priority, boolean receiveCanceled, Consumer<Event> consumer,
                 MethodHandle handle, Object owner, Class<?> genericFilter) {
            this.priority = priority;
            this.receiveCanceled = receiveCanceled;
            this.consumer = consumer;
            this.handle = handle;
            this.owner = owner;
            this.genericFilter = genericFilter;
        }
    }

    /** Per-event-class listener buckets, one copy-on-write list per priority (registration order). */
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

        int size() {
            int total = 0;
            for (CopyOnWriteArrayList<Listener> list : byPriority) {
                total += list.size();
            }
            return total;
        }
    }

    private final Map<Class<?>, Bucket> listeners = new ConcurrentHashMap<>();

    @Override
    public void register(Object target) {
        if (target != null) {
            scan(target.getClass(), target);
        }
    }

    /** Registers the static {@code @SubscribeEvent} methods of a subscriber class. */
    public void registerStatic(Class<?> subscriber) {
        if (subscriber != null) {
            scan(subscriber, null);
        }
    }

    private void scan(Class<?> type, Object target) {
        for (Class<?> current = type; current != null && current != Object.class;
             current = current.getSuperclass()) {
            for (Method method : current.getDeclaredMethods()) {
                SubscribeEvent annotation = method.getAnnotation(SubscribeEvent.class);
                if (annotation == null || method.getParameterCount() != 1) {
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
                Consumer<Event> consumer = null;
                try {
                    MethodHandle raw = MethodHandles.lookup().unreflect(method);
                    if (receiver != null) {
                        raw = raw.bindTo(receiver);
                    }
                    handle = raw.asType(MethodType.methodType(void.class, Event.class));
                } catch (Throwable ignored) {
                    final Method fallback = method;
                    consumer = (Event event) -> {
                        try {
                            fallback.invoke(receiver, event);
                        } catch (Throwable t) {
                            reportListenerFailure(event, t);
                        }
                    };
                }
                addListener0(eventType, annotation.priority(), annotation.receiveCanceled(),
                        consumer, handle, owner, null);
            }
        }
    }

    private void add(Class<?> type, Consumer<?> listener) {
        add(type, EventPriority.NORMAL, false, listener, null);
    }

    @SuppressWarnings("unchecked")
    private void add(Class<?> type, EventPriority priority, boolean receiveCanceled,
                     Consumer<?> listener, Object owner) {
        addListener0(type, priority, receiveCanceled, (Consumer<Event>) listener, null, owner, null);
    }

    private void addListener0(Class<?> type, EventPriority priority, boolean receiveCanceled,
                              Consumer<Event> consumer, MethodHandle handle, Object owner,
                              Class<?> genericFilter) {
        EventPriority effective = priority == null ? EventPriority.NORMAL : priority;
        Bucket bucket = listeners.computeIfAbsent(type, k -> new Bucket());
        bucket.byPriority[effective.ordinal()].add(
                new Listener(effective, receiveCanceled, consumer, handle, owner, genericFilter));
    }

    /** Replaces the exception handler installed through {@link BusBuilder}. */
    public void setExceptionHandler(IEventExceptionHandler exceptionHandler) {
        this.exceptionHandler = exceptionHandler;
    }

    private void reportListenerFailure(Event event, Throwable t) {
        if (exceptionHandler != null) {
            exceptionHandler.handleException(this, event, new IEventListener[0], 0, t);
            return;
        }
        Throwable cause = t.getCause() != null ? t.getCause() : t;
        Throwable root = cause;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        System.out.println("[Puzzle] Forge event listener failed: " + cause
                + (root != cause ? " | root: " + root : ""));
        if (System.getProperty("puzzle.debug.events") != null
                || System.getProperty("puzzle.debug.registry") != null
                || root != cause) {
            root.printStackTrace(System.out);
        }
    }

    @Override
    public <T extends Event> void addListener(Consumer<T> consumer) {
        addResolved(consumer, EventPriority.NORMAL, false);
    }

    @Override
    public <T extends Event> void addListener(EventPriority priority, Consumer<T> consumer) {
        addResolved(consumer, priority, false);
    }

    @Override
    public <T extends Event> void addListener(EventPriority priority, boolean receiveCancelled,
                                              Consumer<T> consumer) {
        addResolved(consumer, priority, receiveCancelled);
    }

    @Override
    public <T extends Event> void addListener(EventPriority priority, boolean receiveCancelled,
                                              Class<T> eventType, Consumer<T> consumer) {
        add(eventType, priority, receiveCancelled, consumer, null);
    }

    @Override
    public <T extends GenericEvent<? extends F>, F> void addGenericListener(Class<F> genericClassFilter,
                                                                             Consumer<T> consumer) {
        addGenericResolved(genericClassFilter, consumer, EventPriority.NORMAL, false);
    }

    @Override
    public <T extends GenericEvent<? extends F>, F> void addGenericListener(Class<F> genericClassFilter,
                                                                             EventPriority priority,
                                                                             Consumer<T> consumer) {
        addGenericResolved(genericClassFilter, consumer, priority, false);
    }

    @Override
    public <T extends GenericEvent<? extends F>, F> void addGenericListener(Class<F> genericClassFilter,
                                                                             EventPriority priority,
                                                                             boolean receiveCancelled,
                                                                             Consumer<T> consumer) {
        addGenericResolved(genericClassFilter, consumer, priority, receiveCancelled);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends GenericEvent<? extends F>, F> void addGenericListener(Class<F> genericClassFilter,
                                                                             EventPriority priority,
                                                                             boolean receiveCancelled,
                                                                             Class<T> eventType,
                                                                             Consumer<T> consumer) {
        addListener0(eventType, priority, receiveCancelled, (Consumer<Event>) (Consumer<?>) consumer,
                null, null, genericClassFilter);
    }

    /**
     * Non-generic convenience overload for callers that already hold the raw event class: stores
     * both the generic type filter and the concrete event type without relying on type inference.
     * Kept under a distinct name so it does not clash with the interface's generic overload.
     */
    @SuppressWarnings("unchecked")
    public void addGenericListenerRaw(Class<?> genericFilter, EventPriority priority,
                                       boolean receiveCancelled, Class<?> eventType,
                                       Consumer<?> consumer) {
        addListener0(eventType, priority, receiveCancelled, (Consumer<Event>) (Consumer<?>) consumer,
                null, null, genericFilter);
    }

    @SuppressWarnings("unchecked")
    private <T extends GenericEvent<? extends F>, F> void addGenericResolved(
            Class<F> genericClassFilter, Consumer<T> consumer, EventPriority priority,
            boolean receiveCancelled) {
        Class<?> type = TypeResolver.resolveRawArgument(Consumer.class, consumer.getClass());
        if (type == null || type == Object.class || type == TypeResolver.Unknown.class) {
            System.out.println("[Puzzle] could not resolve the event type of Forge generic listener "
                    + consumer + "; it will never be called");
            return;
        }
        addListener0(type, priority, receiveCancelled, (Consumer<Event>) (Consumer<?>) consumer,
                null, null, genericClassFilter);
    }

    private void addResolved(Consumer<?> consumer, EventPriority priority, boolean receiveCancelled) {
        Class<?> type = TypeResolver.resolveRawArgument(Consumer.class, consumer.getClass());
        if (type == null || type == Object.class || type == TypeResolver.Unknown.class) {
            System.out.println("[Puzzle] could not resolve the event type of Forge listener " + consumer
                    + "; it will never be called");
            return;
        }
        add(type, priority, receiveCancelled, consumer, null);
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
    public boolean post(Event event) {
        // Real eventbus inserts a per-priority phase marker that stamps the event's phase before
        // each listener group; mirror that so post-MONITOR cancellation reports the real
        // IllegalStateException. The shim flattens the superclass listener chain in separate
        // passes, so the phase only advances (never rewinds): the second ancestor pass reuses the
        // already-stamped later phase instead of re-stamping HIGHEST.
        EventPriority stamped = null;
        for (Class<?> type : HIERARCHY.get(event.getClass())) {
            Bucket bucket = listeners.get(type);
            if (bucket == null || bucket.isEmpty()) {
                continue;
            }
            for (EventPriority current : ORDER) {
                if (stamped == null || current.ordinal() > stamped.ordinal()) {
                    event.setPhase(current);
                    stamped = current;
                }
                for (Listener listener : bucket.byPriority[current.ordinal()]) {
                    if (event.isCanceled() && !listener.receiveCanceled) {
                        continue;
                    }
                    if (listener.genericFilter != null && event instanceof GenericEvent<?> generic) {
                        if (!listener.genericFilter.isAssignableFrom(generic.getGenericType())) {
                            continue;
                        }
                    }
                    if (listener.handle != null) {
                        try {
                            listener.handle.invokeExact(event);
                        } catch (Throwable t) {
                            reportListenerFailure(event, t);
                        }
                    } else {
                        try {
                            listener.consumer.accept(event);
                        } catch (Throwable t) {
                            reportListenerFailure(event, t);
                        }
                    }
                }
            }
        }
        // Real eventbus returns the canceled flag as-is (verified against eventbus-6.2.31.jar).
        return event.isCanceled();
    }

    @Override
    public boolean post(Event event, IEventBusInvokeDispatcher dispatcher) {
        return post(event);
    }

    @Override
    public void shutdown() {
    }

    @Override
    public void start() {
    }

    /** Debug helper: how many listeners are registered for a concrete event type. */
    public int listenerCount(Class<?> eventType) {
        Bucket found = listeners.get(eventType);
        return found == null ? 0 : found.size();
    }
}
