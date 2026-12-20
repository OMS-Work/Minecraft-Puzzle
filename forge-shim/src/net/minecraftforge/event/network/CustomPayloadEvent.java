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
package net.minecraftforge.event.network;

import dev.puzzle.platform.forge.family.network.LogicalSide;
import dev.puzzle.platform.forge.family.network.MessageContext;
import dev.puzzle.platform.forge.family.network.NetworkDirection;
import io.netty.channel.Channel;
import io.netty.util.Attribute;
import io.netty.util.AttributeKey;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.thread.BlockableEventLoop;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.lang.reflect.Field;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * Forge 1.21.1 {@code CustomPayloadEvent}（网络入站载荷事件形状）。
 *
 * <p>1.21.1 Forge 的 {@code SimpleChannel} 消息处理器第二参数由旧的
 * {@code Supplier<NetworkEvent.Context>} 改为 {@link Context}（事件 record 的 {@code getSource()}）。
 * 本 shim 保留真实构造器与访问器形状：{@code channel / payloadObject / payload / source /
 * loginIndex}。事件总线桥（{@code BUS}）尚未提供，Forge mod 当前通过 {@code SimpleChannel}
 * 的 consumer 直接拿到 {@link Context}。</p>
 *
 * <p><b>诚实限制</b>：事件类只复刻本机 Forge 52.1.21 参考件的签名；未接入 Forge 新式
 * {@code net.minecraftforge.eventbus.api.bus.EventBus} 的静态 {@code BUS} 字段。</p>
 */
public final class CustomPayloadEvent {

    private final ResourceLocation getChannel;
    private final Object getPayloadObject;
    private final FriendlyByteBuf getPayload;
    private final Context getSource;
    private final int getLoginIndex;

    public CustomPayloadEvent(ResourceLocation getChannel, Object getPayloadObject,
                              Context getSource, int getLoginIndex) {
        this(getChannel, getPayloadObject, null, getSource, getLoginIndex);
    }

    public CustomPayloadEvent(ResourceLocation getChannel, Object getPayloadObject,
                              FriendlyByteBuf getPayload, Context getSource, int getLoginIndex) {
        this.getChannel = getChannel;
        this.getPayloadObject = getPayloadObject;
        this.getPayload = getPayload;
        this.getSource = getSource;
        this.getLoginIndex = getLoginIndex;
    }

    public ResourceLocation getChannel() {
        return getChannel;
    }

    public Object getPayloadObject() {
        return getPayloadObject;
    }

    public FriendlyByteBuf getPayload() {
        return getPayload;
    }

    public Context getSource() {
        return getSource;
    }

    public int getLoginIndex() {
        return getLoginIndex;
    }

    @Override
    public String toString() {
        return "CustomPayloadEvent[channel=" + getChannel + ", payloadObject=" + getPayloadObject
                + ", loginIndex=" + getLoginIndex + "]";
    }

    @Override
    public int hashCode() {
        return Objects.hash(getChannel, getPayloadObject, getPayload, getSource, getLoginIndex);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof CustomPayloadEvent that)) {
            return false;
        }
        return getLoginIndex == that.getLoginIndex
                && Objects.equals(getChannel, that.getChannel)
                && Objects.equals(getPayloadObject, that.getPayloadObject)
                && Objects.equals(getPayload, that.getPayload)
                && Objects.equals(getSource, that.getSource);
    }

    /**
     * Per-payload context handed to Forge {@code SimpleChannel} consumers.
     *
     * <p>Shape and semantics mirror Forge 52.1.21 {@code CustomPayloadEvent.Context}:
     * {@code client} is {@code connection.getReceiving() == PacketFlow.CLIENTBOUND};
     * {@code getSender()} resolves the {@link ServerPlayer} from the connection's
     * {@link ServerGamePacketListenerImpl}; {@code enqueueWork(Runnable)} runs inline when already on
     * the side's main thread, otherwise submits to that side's {@link BlockableEventLoop}.</p>
     *
     * <p>For family dispatch the neutral {@link MessageContext} carries no {@link Connection}; in
     * that case the context is created from the endpoint's {@link LogicalSide} (or, on the legacy
     * loopback channel, from the arrival direction) and optionally a dispatch peer supplied by the
     * Forge payload bridge.</p>
     */
    public static class Context {

        private final Connection connection;
        private final boolean client;
        private boolean packetHandled;
        /** Shim-only sender fallback when a real dispatch peer was captured without a Connection. */
        private final ServerPlayer senderFallback;

        /** Constructor matching Forge's {@code Context(Connection)}. */
        public Context(Connection connection) {
            this(connection != null && connection.getReceiving() == PacketFlow.CLIENTBOUND,
                    connection, null);
        }

        private Context(boolean client, Connection connection, ServerPlayer senderFallback) {
            this.connection = connection;
            this.client = client;
            this.senderFallback = senderFallback;
        }

        /** Build a context for a family handler invocation without connection/peer details. */
        public static Context fromMessageContext(MessageContext messageContext) {
            return fromMessageContext(messageContext, null, null);
        }

        /** Build a context for a family handler invocation with optional dispatch peer details. */
        public static Context fromMessageContext(MessageContext messageContext,
                                                 Connection connection, ServerPlayer sender) {
            Objects.requireNonNull(messageContext, "messageContext");
            LogicalSide side = messageContext.side();
            boolean clientSide;
            if (side != null) {
                clientSide = side == LogicalSide.CLIENT;
            } else {
                // Legacy loopback channel: infer the receiving side from the arrival direction.
                clientSide = messageContext.direction() == NetworkDirection.SERVER_TO_CLIENT;
            }
            return new Context(clientSide, connection, sender);
        }

        /** Create a context with explicit side/peer data (used by shim layer and self-tests). */
        public static Context forSide(boolean clientSide, Connection connection, ServerPlayer sender) {
            return new Context(clientSide, connection, sender);
        }

        public boolean isClientSide() {
            return client;
        }

        public boolean isServerSide() {
            return !isClientSide();
        }

        public Connection getConnection() {
            return connection;
        }

        @SuppressWarnings("unchecked")
        public <T> Attribute<T> attr(AttributeKey<T> key) {
            Objects.requireNonNull(key, "key");
            Connection conn = connection;
            if (conn == null) {
                return null;
            }
            Channel channel = channelOf(conn);
            return channel == null ? null : channel.attr(key);
        }

        public void setPacketHandled(boolean packetHandled) {
            this.packetHandled = packetHandled;
        }

        public boolean getPacketHandled() {
            return packetHandled;
        }

        public CompletableFuture<Void> enqueueWork(Runnable task) {
            Objects.requireNonNull(task, "task");
            BlockableEventLoop<?> loop = null;
            if (client) {
                net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
                if (minecraft != null) {
                    loop = minecraft;
                }
            } else {
                net.minecraft.server.MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
                if (server != null) {
                    loop = server;
                }
            }
            if (loop != null) {
                if (loop.isSameThread()) {
                    task.run();
                    return CompletableFuture.completedFuture(null);
                }
                @SuppressWarnings("unchecked")
                CompletableFuture<Void> future = (CompletableFuture<Void>) loop.submit(task);
                return future;
            }
            task.run();
            return CompletableFuture.completedFuture(null);
        }

        public ServerPlayer getSender() {
            Connection conn = connection;
            if (conn != null) {
                PacketListener listener = conn.getPacketListener();
                if (listener instanceof ServerGamePacketListenerImpl impl) {
                    return impl.player;
                }
            }
            return senderFallback;
        }

        private static volatile Field channelField;
        private static volatile boolean channelFieldResolved;

        /** Resolve the backing Netty channel of a {@link Connection} if available. */
        private static Channel channelOf(Connection connection) {
            try {
                Channel direct = null;
                if (!channelFieldResolved) {
                    synchronized (Context.class) {
                        if (!channelFieldResolved) {
                            try {
                                channelField = Connection.class.getDeclaredField("channel");
                                channelField.setAccessible(true);
                            } catch (Throwable ignored) {
                                channelField = null;
                            }
                            channelFieldResolved = true;
                        }
                    }
                }
                Field field = channelField;
                if (field != null) {
                    direct = (Channel) field.get(connection);
                }
                return direct;
            } catch (Throwable ignored) {
                return null;
            }
        }
    }
}