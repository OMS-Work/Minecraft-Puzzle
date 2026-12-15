/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.fabric.api.event.lifecycle.v1;

import net.fabricmc.fabric.api.event.Event;
import net.minecraft.server.MinecraftServer;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Minimal server lifecycle events, dispatched from Puzzle's internal mixin. */
public final class ServerLifecycleEvents {

    public interface ServerStarting {
        void onServerStarting(MinecraftServer server);
    }

    public interface ServerStarted {
        void onServerStarted(MinecraftServer server);
    }

    public interface ServerStopping {
        void onServerStopping(MinecraftServer server);
    }

    public interface ServerStopped {
        void onServerStopped(MinecraftServer server);
    }

    public interface EndDataPackReload {
        void endDataPackReload(MinecraftServer server,
                               net.minecraft.server.packs.resources.ResourceManager resourceManager, boolean success);
    }

    public static final Event<EndDataPackReload> END_DATA_PACK_RELOAD = event(EndDataPackReload.class);

    public interface SyncDataPackContents {
        void onSyncDataPackContents(MinecraftServer server, java.util.Map<java.util.UUID, ?> players, boolean joined);
    }

    public static final Event<SyncDataPackContents> SYNC_DATA_PACK_CONTENTS = event(SyncDataPackContents.class);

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
                            Class<?> returnType = method.getReturnType();
                            if (returnType == boolean.class) return false;
                            if (returnType == int.class) return 0;
                            if (returnType == long.class) return 0L;
                            if (returnType == float.class) return 0f;
                            if (returnType == double.class) return 0d;
                            return null;
                        });
            }
        };
    }

    public static final Event<ServerStarting> SERVER_STARTING = event(ServerStarting.class);
    public static final Event<ServerStopping> SERVER_STOPPING = event(ServerStopping.class);
    public static final Event<ServerStopped> SERVER_STOPPED = event(ServerStopped.class);

    public static final Event<ServerStarted> SERVER_STARTED = new Event<>() {
        private final List<ServerStarted> listeners = new CopyOnWriteArrayList<>();

        @Override
        public void register(ServerStarted listener) {
            listeners.add(listener);
        }

        @Override
        public ServerStarted invoker() {
            return server -> {
                for (ServerStarted listener : listeners) {
                    listener.onServerStarted(server);
                }
            };
        }
    };

    private ServerLifecycleEvents() {
    }
}
