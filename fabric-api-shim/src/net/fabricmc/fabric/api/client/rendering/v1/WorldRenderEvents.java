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
package net.fabricmc.fabric.api.client.rendering.v1;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;

/** Fabric world render events. */
public final class WorldRenderEvents {

    @FunctionalInterface
    public interface Start {
        void onStart(WorldRenderContext context);
    }

    @FunctionalInterface
    public interface AfterSetup {
        void afterSetup(WorldRenderContext context);
    }

    @FunctionalInterface
    public interface BeforeEntities {
        void beforeEntities(WorldRenderContext context);
    }

    @FunctionalInterface
    public interface AfterEntities {
        void afterEntities(WorldRenderContext context);
    }

    @FunctionalInterface
    public interface AfterTranslucent {
        void afterTranslucent(WorldRenderContext context);
    }

    @FunctionalInterface
    public interface Last {
        void onLast(WorldRenderContext context);
    }

    @FunctionalInterface
    public interface End {
        void onEnd(WorldRenderContext context);
    }

    private static <T> Event<T> event(Class<T> type, java.util.function.Consumer<T> invoker) {
        return EventFactory.createArrayBacked(type, listeners -> {
            T proxy = invoker == null ? null : null;
            return createInvoker(type, listeners);
        });
    }

    @SuppressWarnings("unchecked")
    private static <T> T createInvoker(Class<T> type, T[] listeners) {
        return (T) java.lang.reflect.Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (proxy, method, args) -> {
                    for (T listener : listeners) {
                        method.invoke(listener, args);
                    }
                    return null;
                });
    }

    private static <T> Event<T> make(Class<T> type) {
        return EventFactory.createArrayBacked(type, listeners -> createInvoker(type, listeners));
    }

    public static final Event<Start> START = make(Start.class);
    public static final Event<AfterSetup> AFTER_SETUP = make(AfterSetup.class);
    public static final Event<BeforeEntities> BEFORE_ENTITIES = make(BeforeEntities.class);
    public static final Event<AfterEntities> AFTER_ENTITIES = make(AfterEntities.class);
    public static final Event<AfterTranslucent> AFTER_TRANSLUCENT = make(AfterTranslucent.class);
    public static final Event<Last> LAST = make(Last.class);
    public static final Event<End> END = make(End.class);

    private WorldRenderEvents() {
    }
}