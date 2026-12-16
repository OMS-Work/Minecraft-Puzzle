/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.fabric.api.entity.event.v1;

import net.fabricmc.fabric.api.event.Event;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Fabric API entity world change events (shim). */
public final class ServerEntityWorldChangeEvents {

    public interface AfterPlayerChange {
        void afterChangeWorld(ServerPlayer player, ServerLevel origin, ServerLevel destination);
    }

    public interface AfterEntityChange {
        void afterChangeWorld(Entity entity, ServerLevel origin, ServerLevel destination);
    }

    private static <T> Event<T> event(Class<T> type) {
        return new Event<>() {
            private final List<T> listeners = new CopyOnWriteArrayList<>();

            @Override
            public void register(T listener) {
                listeners.add(listener);
            }

            @Override
            @SuppressWarnings("unchecked")
            public T invoker() {
                return (T) java.lang.reflect.Proxy.newProxyInstance(
                        type.getClassLoader(), new Class<?>[]{type},
                        (proxy, method, args) -> {
                            for (T listener : listeners) {
                                method.invoke(listener, args);
                            }
                            return null;
                        });
            }
        };
    }

    public static final Event<AfterPlayerChange> AFTER_PLAYER_CHANGE_WORLD =
            event(AfterPlayerChange.class);

    public static final Event<AfterEntityChange> AFTER_ENTITY_CHANGE_WORLD =
            event(AfterEntityChange.class);

    private ServerEntityWorldChangeEvents() {
    }
}