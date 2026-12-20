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
package net.minecraftforge.network;

import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;

import java.lang.reflect.Field;

/**
 * Captures the real connection/player of an inbound Forge payload for the current dispatch.
 *
 * <p>The family {@code ChannelService} carries only neutral context. The Forge payload bridge
 * captures the connection (and server player, when known) in a thread-local while dispatching a
 * real payload; {@link RealConnectionDispatcher} re-attaches the captured peer when the handler
 * task is queued onto the main thread, so {@code CustomPayloadEvent.Context.getSender()} /
 * {@code getConnection()} see the real peer inside the consumer.</p>
 */
final class InboundPeer {

    record Peer(Connection connection, ServerPlayer sender) {
    }

    private static final ThreadLocal<Peer> CURRENT = new ThreadLocal<>();

    private InboundPeer() {
    }

    static Peer current() {
        return CURRENT.get();
    }

    static Peer swap(Peer peer) {
        Peer previous = CURRENT.get();
        if (peer == null) {
            CURRENT.remove();
        } else {
            CURRENT.set(peer);
        }
        return previous;
    }

    /** Wrap a handler task so the peer active at enqueue time is visible when it runs. */
    static Runnable wrap(Runnable task) {
        Peer captured = CURRENT.get();
        if (captured == null) {
            return task;
        }
        return () -> {
            Peer previous = CURRENT.get();
            CURRENT.set(captured);
            try {
                task.run();
            } finally {
                if (previous == null) {
                    CURRENT.remove();
                } else {
                    CURRENT.set(previous);
                }
            }
        };
    }

    /** Resolve the {@code connection} field of a packet listener (client or server). */
    static Connection connectionOf(Object listener) {
        if (listener == null) {
            return null;
        }
        for (Class<?> type = listener.getClass(); type != null && type != Object.class;
             type = type.getSuperclass()) {
            try {
                Field field = type.getDeclaredField("connection");
                if (field.getType() == Connection.class) {
                    field.setAccessible(true);
                    return (Connection) field.get(listener);
                }
            } catch (NoSuchFieldException ignored) {
                // walk up to the shared listener base classes
            } catch (Throwable ignored) {
                return null;
            }
        }
        return null;
    }

    /** Connection of the currently connected client, or {@code null} on a dedicated server. */
    static Connection clientConnection() {
        try {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft == null) {
                return null;
            }
            return connectionOf(minecraft.getConnection());
        } catch (Throwable ignored) {
            return null;
        }
    }
}