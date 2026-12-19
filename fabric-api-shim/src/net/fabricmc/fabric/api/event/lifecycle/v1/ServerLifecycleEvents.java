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
package net.fabricmc.fabric.api.event.lifecycle.v1;

import net.fabricmc.fabric.api.event.Event;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.CloseableResourceManager;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Server lifecycle events. */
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

    public interface StartDataPackReload {
        void startDataPackReload(MinecraftServer server, CloseableResourceManager resourceManager);
    }

    public interface EndDataPackReload {
        void endDataPackReload(MinecraftServer server, CloseableResourceManager resourceManager, boolean success);
    }

    public interface BeforeSave {
        void onBeforeSave(MinecraftServer server, boolean flush, boolean forced);
    }

    public interface AfterSave {
        void onAfterSave(MinecraftServer server, boolean flush, boolean forced);
    }

    public interface SyncDataPackContents {
        void onSyncDataPackContents(ServerPlayer player, boolean joined);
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
    public static final Event<StartDataPackReload> START_DATA_PACK_RELOAD = event(StartDataPackReload.class);
    public static final Event<EndDataPackReload> END_DATA_PACK_RELOAD = event(EndDataPackReload.class);
    public static final Event<BeforeSave> BEFORE_SAVE = event(BeforeSave.class);
    public static final Event<AfterSave> AFTER_SAVE = event(AfterSave.class);
    public static final Event<SyncDataPackContents> SYNC_DATA_PACK_CONTENTS = event(SyncDataPackContents.class);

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
