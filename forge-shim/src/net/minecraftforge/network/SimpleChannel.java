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
import dev.puzzle.platform.forge.family.network.MessageDecoder;
import dev.puzzle.platform.forge.family.network.MessageEncoder;
import dev.puzzle.platform.forge.family.network.MessageHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Forge {@code SimpleChannel}（1.21.1 形状）。
 *
 * <p>本类把频道与消息登记委托给家族内核 {@link ChannelService}：频道按
 * {@code ResourceLocation + 协议版本} 注册，消息以整数 id 绑定编解码器与处理器；发送经同 JVM
 * loopback 队列完成「编码 → 解码 → 处理器回调」的真实往返。</p>
 *
 * <p><b>诚实限制</b>：当前不建立真实跨进程 socket；方向仅记录进 {@link NetworkEvent.Context}，
 * 不做客户端/服务端分侧派发。真实网络接入在后续波次由 shim 层接平台连接与线程调度。</p>
 */
public final class SimpleChannel {

    private final ResourceLocation name;
    private final String protocolVersion;
    private final ChannelService service;

    SimpleChannel(ResourceLocation name, String protocolVersion) {
        this.name = name;
        this.protocolVersion = protocolVersion;
        this.service = ChannelService.channel(name.toString(), protocolVersion);
    }

    public ResourceLocation getName() {
        return name;
    }

    public String getProtocolVersion() {
        return protocolVersion;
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
     * @param handler  invoked on the main-thread callback; may be {@code null}
     */
    public <MSG> void registerMessage(int id,
                                     Class<MSG> type,
                                     BiConsumer<MSG, FriendlyByteBuf> encoder,
                                     Function<FriendlyByteBuf, MSG> decoder,
                                     BiConsumer<MSG, Supplier<NetworkEvent.Context>> handler) {
        MessageEncoder<MSG> familyEncoder = ChannelBridge.wrapEncoder(encoder);
        MessageDecoder<MSG> familyDecoder = ChannelBridge.wrapDecoder(decoder);
        MessageHandler<MSG> familyHandler = (message, context) -> {
            if (handler != null) {
                handler.accept(message, () -> new NetworkEvent.Context(context));
            }
        };
        service.registerMessage(id, type, familyEncoder, familyDecoder, familyHandler);
    }

    /** Register a message type without a handler (codec-only registration). */
    public <MSG> void registerMessage(int id,
                                     Class<MSG> type,
                                     BiConsumer<MSG, FriendlyByteBuf> encoder,
                                     Function<FriendlyByteBuf, MSG> decoder) {
        registerMessage(id, type, encoder, decoder, null);
    }

    // ------------------------------------------------------------------ send

    /** Enqueue a message on the channel (loopback, bidirectional). */
    public <MSG> void send(MSG message) {
        service.send(message, dev.puzzle.platform.forge.family.network.NetworkDirection.BIDIRECTIONAL);
    }

    /** Send a message client -> server (loopback queue; direction recorded in the context). */
    public <MSG> void sendToServer(MSG message) {
        service.sendToServer(message);
    }

    /** Send a message server -> client (loopback queue; direction recorded in the context). */
    public <MSG> void sendToClient(MSG message) {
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
        private BiConsumer<MSG, Supplier<NetworkEvent.Context>> consumer;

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
                BiConsumer<MSG, Supplier<NetworkEvent.Context>> consumer) {
            this.consumer = consumer;
            return this;
        }

        public MessageBuilder<MSG> consumerNetworkThread(
                BiConsumer<MSG, Supplier<NetworkEvent.Context>> consumer) {
            this.consumer = consumer;
            return this;
        }

        /** Finish registration and add the message to the channel. */
        public void add() {
            channel.registerMessage(id, type, encoder, decoder, consumer);
        }
    }
}
