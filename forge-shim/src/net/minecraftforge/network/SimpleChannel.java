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
package net.minecraftforge.network;

import dev.puzzle.platform.forge.family.network.ChannelService;
import dev.puzzle.platform.forge.family.network.LogicalSide;
import dev.puzzle.platform.forge.family.network.MessageDecoder;
import dev.puzzle.platform.forge.family.network.MessageEncoder;
import dev.puzzle.platform.forge.family.network.MessageHandler;
import dev.puzzle.platform.forge.family.network.NetworkDirection;
import dev.puzzle.platform.forge.family.network.NetworkTransport;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Forge {@code SimpleChannel}（1.21.1 形状）。
 *
 * <p>本类把频道与消息登记委托给家族内核 {@link ChannelService}：频道按
 * {@code ResourceLocation + 协议版本} 注册，消息以整数 id 绑定编解码器与处理器；出站帧经所挂
 * {@link NetworkTransport} 送出，入站帧由家族服务按侧别/方向派发。未挂传输时退化为既有同 JVM
 * loopback 队列往返。</p>
 *
 * <p><b>诚实限制</b>：跨进程 TCP 套接字传输已可用，但尚未接入 Minecraft 客户端/服务端 Netty
 * 通道；处理器在传输读取线程回调，主线程切回未做；按收件人的路由选择待平台连接接入后补全。</p>
 */
public final class SimpleChannel {

    private final ResourceLocation name;
    private final String protocolVersion;
    private final ChannelService service;

    SimpleChannel(ResourceLocation name, String protocolVersion) {
        this.name = name;
        this.protocolVersion = protocolVersion;
        this.service = ChannelService.channel(name.toString(), protocolVersion);
        this.service.setInboundDispatcher(RealConnectionDispatcher.INSTANCE);
    }

    SimpleChannel(ResourceLocation name, String protocolVersion, LogicalSide side,
                  String clientAccepted, String serverAccepted) {
        this.name = name;
        this.protocolVersion = protocolVersion;
        this.service = ChannelService.endpoint(name.toString(), protocolVersion, side,
                clientAccepted, serverAccepted);
        this.service.setInboundDispatcher(RealConnectionDispatcher.INSTANCE);
    }

    public ResourceLocation getName() {
        return name;
    }

    public String getProtocolVersion() {
        return protocolVersion;
    }

    /** Logical side this endpoint runs on; {@code null} on the legacy loopback channel. */
    public LogicalSide getSide() {
        return service.side();
    }

    /** Family channel backing this Forge channel. */
    ChannelService service() {
        return service;
    }

    // ------------------------------------------------------------------ register

    /**
     * Register a message type (bidirectional) with the Forge 1.21.1 codec lambda pair.
     *
     * @param id       message id (0..255)
     * @param type     message class
     * @param encoder  writes the message into a {@link FriendlyByteBuf}
     * @param decoder  reads the message from a {@link FriendlyByteBuf}
     * @param handler  invoked on the callback; may be {@code null}
     */
    public <MSG> void registerMessage(int id,
                                     Class<MSG> type,
                                     BiConsumer<MSG, FriendlyByteBuf> encoder,
                                     Function<FriendlyByteBuf, MSG> decoder,
                                     BiConsumer<MSG, CustomPayloadEvent.Context> handler) {
        registerMessage(id, type, encoder, decoder, handler, NetworkDirection.BIDIRECTIONAL);
    }

    /** Register a message type with an explicit transport direction. */
    public <MSG> void registerMessage(int id,
                                     Class<MSG> type,
                                     BiConsumer<MSG, FriendlyByteBuf> encoder,
                                     Function<FriendlyByteBuf, MSG> decoder,
                                     BiConsumer<MSG, CustomPayloadEvent.Context> handler,
                                     NetworkDirection direction) {
        MessageEncoder<MSG> familyEncoder = ChannelBridge.wrapEncoder(encoder);
        MessageDecoder<MSG> familyDecoder = ChannelBridge.wrapDecoder(decoder);
        MessageHandler<MSG> familyHandler = (message, context) -> {
            if (handler != null) {
                InboundPeer.Peer peer = InboundPeer.current();
                handler.accept(message, CustomPayloadEvent.Context.fromMessageContext(context,
                        peer == null ? null : peer.connection(),
                        peer == null ? null : peer.sender()));
            }
        };
        service.registerMessage(id, type, familyEncoder, familyDecoder, familyHandler, direction);
    }

    /** Register a message type without a handler (codec-only registration). */
    public <MSG> void registerMessage(int id,
                                     Class<MSG> type,
                                     BiConsumer<MSG, FriendlyByteBuf> encoder,
                                     Function<FriendlyByteBuf, MSG> decoder) {
        registerMessage(id, type, encoder, decoder, null);
    }

    // ------------------------------------------------------------------ transport / handshake

    /** Attach the outbound/inbound transport used by this channel. */
    public void attachTransport(NetworkTransport transport) {
        service.attachTransport(transport);
    }

    /** Whether the remote endpoint's protocol version is accepted on this side. */
    public boolean acceptsVersion(String remoteVersion) {
        return service.acceptsVersion(remoteVersion);
    }

    /** Reject a mismatched handshake. */
    public void assertHandshake(String remoteVersion) {
        service.assertHandshake(remoteVersion);
    }

    // ------------------------------------------------------------------ send

    /** Enqueue a message on the channel (loopback, bidirectional). */
    public <MSG> void send(MSG message) {
        service.send(message, NetworkDirection.BIDIRECTIONAL);
    }

    /**
     * Send a message client -> server. A {@link CustomPacketPayload} traverses the live
     * connection when the client is connected; non-payload messages keep the family transport.
     */
    public <MSG> void sendToServer(MSG message) {
        if (message instanceof CustomPacketPayload payload) {
            PacketDistributor.sendToServer(payload);
            return;
        }
        service.sendToServer(message);
    }

    /**
     * Send a message server -> client. A {@link CustomPacketPayload} traverses the live
     * connection to all connected players; non-payload messages keep the family transport.
     */
    public <MSG> void sendToClient(MSG message) {
        if (message instanceof CustomPacketPayload payload) {
            PacketDistributor.send(this, PacketDistributor.PacketTarget.ALL, payload);
            return;
        }
        service.sendToClient(message);
    }

    /** Send a message through the given distributor target (loopback direction mapping). */
    public <MSG> void send(MSG message, PacketDistributor.PacketTarget target) {
        PacketDistributor.send(this, target, message);
    }

    // ------------------------------------------------------------------ builder

    /** Fluent message builder (Forge {@code messageBuilder} shape). */
    public <MSG> MessageBuilder<MSG> messageBuilder(Class<MSG> type, int id) {
        return new MessageBuilder<>(this, type, id);
    }

    @Override
    public String toString() {
        return "SimpleChannel[" + name + "]";
    }

    /** Fluent registration builder for one message type. */
    public static final class MessageBuilder<MSG> {

        private final SimpleChannel channel;
        private final Class<MSG> type;
        private final int id;
        private BiConsumer<MSG, FriendlyByteBuf> encoder;
        private Function<FriendlyByteBuf, MSG> decoder;
        private BiConsumer<MSG, CustomPayloadEvent.Context> consumer;
        private NetworkDirection direction = NetworkDirection.BIDIRECTIONAL;

        private MessageBuilder(SimpleChannel channel, Class<MSG> type, int id) {
            this.channel = channel;
            this.type = type;
            this.id = id;
        }

        public MessageBuilder<MSG> encoder(BiConsumer<MSG, FriendlyByteBuf> encoder) {
            this.encoder = encoder;
            return this;
        }

        public MessageBuilder<MSG> decoder(Function<FriendlyByteBuf, MSG> decoder) {
            this.decoder = decoder;
            return this;
        }

        public MessageBuilder<MSG> consumerMainThread(
                BiConsumer<MSG, CustomPayloadEvent.Context> consumer) {
            this.consumer = consumer;
            return this;
        }

        public MessageBuilder<MSG> consumerNetworkThread(
                BiConsumer<MSG, CustomPayloadEvent.Context> consumer) {
            this.consumer = consumer;
            return this;
        }

        /** Restrict the registered message to one transport direction. */
        public MessageBuilder<MSG> direction(NetworkDirection direction) {
            this.direction = direction;
            return this;
        }

        /** Finish registration and add the message to the channel. */
        public SimpleChannel add() {
            channel.registerMessage(id, type, encoder, decoder, consumer, direction);
            return channel;
        }
    }
}
