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
            private volatile T cachedInvoker;

            @Override
            @SuppressWarnings("unchecked")
            public T invoker() {
                T invoker = cachedInvoker;
                if (invoker == null) {
                    synchronized (this) {
                        invoker = cachedInvoker;
                        if (invoker == null) {
                            T[] array = (T[]) Array.newInstance(type, registered.size());
                            invoker = invokerFactory.apply(registered.toArray(array));
                            cachedInvoker = invoker;
                        }
                    }
                }
                return invoker;
            }

            @Override
            public void register(T listener) {
                synchronized (this) {
                    registered.add(listener);
                    cachedInvoker = null;
                }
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
