/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.fabric.api.event;

import java.lang.reflect.Array;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

/** Minimal Fabric EventFactory: events fan out to registered listeners through a proxy. */
public final class EventFactory {

    private EventFactory() {
    }

    public static <T> Event<T> create(Class<T> type) {
        List<T> listeners = new CopyOnWriteArrayList<>();
        @SuppressWarnings("unchecked")
        T invoker = (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (proxy, method, args) -> {
                    Object result = null;
                    for (T listener : listeners) {
                        Object value = method.invoke(listener, args);
                        if (method.getReturnType() != void.class) {
                            result = value;
                        }
                    }
                    if (method.getReturnType() == boolean.class) {
                        return result != null && (Boolean) result;
                    }
                    return result;
                });
        return new Event<>() {
            @Override
            public T invoker() {
                return invoker;
            }

            @Override
            public void register(T listener) {
                listeners.add(listener);
            }
        };
    }

    @SuppressWarnings("unchecked")
    public static <T> Event<T> createArrayBacked(Class<T> type, Function<T[], T> invokerFactory) {
        return createArrayBacked(type, invokerFactory, (T[]) Array.newInstance(type, 0));
    }

    @SafeVarargs
    public static <T> Event<T> createArrayBacked(Class<T> type, Function<T[], T> invokerFactory, T... listeners) {
        List<T> registered = new CopyOnWriteArrayList<>(Arrays.asList(listeners));
        return new Event<>() {
            @Override
            @SuppressWarnings("unchecked")
            public T invoker() {
                T[] array = (T[]) Array.newInstance(type, registered.size());
                return invokerFactory.apply(registered.toArray(array));
            }

            @Override
            public void register(T listener) {
                registered.add(listener);
            }
        };
    }

    @SafeVarargs
    public static <T> Event<T> createWithPhases(Class<T> type, Function<T[], T> invokerFactory,
                                                net.minecraft.resources.ResourceLocation... defaultPhases) {
        // Phase ordering is not implemented; listeners are invoked in registration order.
        T[] empty = (T[]) java.lang.reflect.Array.newInstance(type, 0);
        return createArrayBacked(type, invokerFactory, empty);
    }

    /** Compatibility overload used by some mods: (type, firstListener, invokerFactory). */
    public static <T> Event<T> createArrayBacked(Class<T> type, Object firstListener,
                                                 Function<T[], T> invokerFactory) {
        return createArrayBacked(type, invokerFactory);
    }

    @SafeVarargs
    public static <T> Event<T> createArrayBacked(Class<T> type, T... listeners) {
        Event<T> event = create(type);
        for (T listener : listeners) {
            event.register(listener);
        }
        return event;
    }
}
