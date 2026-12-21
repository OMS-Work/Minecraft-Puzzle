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

/** Forge SimpleChannel（1.21.1 形状）。 */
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

    /** Register a message type (bidirectional) with the Forge 1.21.1 codec lambda pair. */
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

    /** Enqueue a message on the channel (loopback, bidirectional). */
    public <MSG> void send(MSG message) {
        service.send(message, NetworkDirection.BIDIRECTIONAL);
    }

    /** Send a message client -> server. */
    public <MSG> void sendToServer(MSG message) {
        if (message instanceof CustomPacketPayload payload) {
            PacketDistributor.sendToServer(payload);
            return;
        }
        service.sendToServer(message);
    }

    /** Send a message server -> client. */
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
