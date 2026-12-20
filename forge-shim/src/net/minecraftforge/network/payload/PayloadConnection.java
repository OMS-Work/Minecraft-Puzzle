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
package net.minecraftforge.network.payload;

import io.netty.util.AttributeKey;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraftforge.network.NetworkProtocol;
import net.minecraftforge.network.payload.handler.PayloadHandlerProtocol;
import net.minecraftforge.network.simple.handler.SimplePacket;

import java.util.function.Consumer;

/**
 * Forge 1.21.1 {@code PayloadConnection}（新式载荷通道连接形状）。
 *
 * <p>对齐上游 {@code net.minecraftforge.network.payload.PayloadConnection}：按协议阶段
 * （{@link #configuration()} / {@link #login()} / {@link #play()} / {@link #any()}）取出
 * {@link PayloadProtocol}，再由其按方向（clientbound / serverbound）取得 {@link PayloadFlow}
 * 登记载荷类型。{@code ChannelBuilder.payloadChannel()} 的返回类型即本接口的
 * {@code PayloadConnection<CustomPacketPayload>} 特化。</p>
 *
 * <p>Handler 协议路径：以 {@link AttributeKey} 调用 {@link #protocol(AttributeKey, NetworkProtocol)}
 * 取得 {@code PayloadHandlerProtocol}；该阶段登记的载荷须实现 {@link SimplePacket}，入站时
 * 回调其 {@code handle(CTX, Context)}。</p>
 *
 * @param <BASE> base payload type carried by this connection
 */
public interface PayloadConnection<BASE extends CustomPacketPayload> {

    /**
     * Open a protocol stage for the given network protocol.
     *
     * @param protocol the network protocol stage
     * @param <BUF>    buffer type carried by the protocol
     * @param <NEWBASE> payload type registered under this protocol
     * @return the protocol handle used to bind flows and payload types
     */
    <BUF extends FriendlyByteBuf, NEWBASE extends CustomPacketPayload>
            PayloadProtocol<BUF, NEWBASE> protocol(NetworkProtocol<BUF> protocol);

    /**
     * Open a handler protocol stage bound to the given attribute key.
     *
     * @param key      attribute key identifying the connection-bound handler context
     * @param protocol the network protocol stage
     * @param <BUF>    buffer type carried by the protocol
     * @param <CTX>    handler context type attached to the connection
     * @param <NEWBASE> payload type registered under this protocol (must implement {@link SimplePacket})
     * @return the handler protocol handle used to bind flows and handler payloads
     */
    <BUF extends FriendlyByteBuf, CTX,
            NEWBASE extends SimplePacket<CTX> & CustomPacketPayload>
            PayloadHandlerProtocol<BUF, NEWBASE> protocol(AttributeKey<CTX> key, NetworkProtocol<BUF> protocol);

    /** Bind a handler context value to the given attribute key (offline/selftest fallback). */
    default <CTX> void setAttribute(AttributeKey<CTX> key, CTX value) {
        // No-op by default; the concrete connection stores the handler context.
    }

    /** Open a protocol stage and immediately configure it with the given consumer. */
    default <BUF extends FriendlyByteBuf> PayloadConnection<BASE> protocol(
            NetworkProtocol<BUF> protocol, Consumer<PayloadProtocol<BUF, BASE>> consumer) {
        PayloadProtocol<BUF, BASE> stage = protocol(protocol);
        if (consumer != null) {
            consumer.accept(stage);
        }
        return this;
    }

    /** Open a handler protocol stage and immediately configure it with the given consumer. */
    default <BUF extends FriendlyByteBuf, CTX,
            NEWBASE extends SimplePacket<CTX> & CustomPacketPayload> PayloadConnection<BASE> protocol(
            AttributeKey<CTX> key, NetworkProtocol<BUF> protocol,
            Consumer<PayloadHandlerProtocol<BUF, NEWBASE>> consumer) {
        PayloadHandlerProtocol<BUF, NEWBASE> stage = protocol(key, protocol);
        if (consumer != null) {
            consumer.accept(stage);
        }
        return this;
    }

    /** Configuration-stage protocol (FriendlyByteBuf). */
    default PayloadProtocol<FriendlyByteBuf, BASE> configuration() {
        return protocol(NetworkProtocol.CONFIGURATION);
    }

    /** Configuration-stage handler protocol (FriendlyByteBuf). */
    default <CTX, NEWBASE extends SimplePacket<CTX> & CustomPacketPayload>
            PayloadHandlerProtocol<FriendlyByteBuf, NEWBASE> configuration(AttributeKey<CTX> key) {
        return protocol(key, NetworkProtocol.CONFIGURATION);
    }

    /** Login-stage protocol (FriendlyByteBuf). */
    default PayloadProtocol<FriendlyByteBuf, BASE> login() {
        return protocol(NetworkProtocol.LOGIN);
    }

    /** Login-stage handler protocol (FriendlyByteBuf). */
    default <CTX, NEWBASE extends SimplePacket<CTX> & CustomPacketPayload>
            PayloadHandlerProtocol<FriendlyByteBuf, NEWBASE> login(AttributeKey<CTX> key) {
        return protocol(key, NetworkProtocol.LOGIN);
    }

    /** Play-stage protocol (RegistryFriendlyByteBuf). */
    default PayloadProtocol<RegistryFriendlyByteBuf, BASE> play() {
        return protocol(NetworkProtocol.PLAY);
    }

    /** Play-stage handler protocol (RegistryFriendlyByteBuf). */
    default <CTX, NEWBASE extends SimplePacket<CTX> & CustomPacketPayload>
            PayloadHandlerProtocol<RegistryFriendlyByteBuf, NEWBASE> play(AttributeKey<CTX> key) {
        return protocol(key, NetworkProtocol.PLAY);
    }

    /** Protocol covering every stage (FriendlyByteBuf). */
    default PayloadProtocol<FriendlyByteBuf, BASE> any() {
        return protocol(NetworkProtocol.LOGIN);
    }

    /** Handler protocol covering every stage (FriendlyByteBuf). */
    default <CTX, NEWBASE extends SimplePacket<CTX> & CustomPacketPayload>
            PayloadHandlerProtocol<FriendlyByteBuf, NEWBASE> any(AttributeKey<CTX> key) {
        return protocol(key, NetworkProtocol.LOGIN);
    }

    /** Configure the configuration stage with the given consumer. */
    default PayloadConnection<BASE> configuration(
            Consumer<PayloadProtocol<FriendlyByteBuf, BASE>> consumer) {
        PayloadProtocol<FriendlyByteBuf, BASE> stage = configuration();
        if (consumer != null) {
            consumer.accept(stage);
        }
        return this;
    }

    /** Configure the configuration handler stage with the given consumer. */
    default <CTX, NEWBASE extends SimplePacket<CTX> & CustomPacketPayload> PayloadConnection<BASE> configuration(
            AttributeKey<CTX> key, Consumer<PayloadHandlerProtocol<FriendlyByteBuf, NEWBASE>> consumer) {
        PayloadHandlerProtocol<FriendlyByteBuf, NEWBASE> stage = configuration(key);
        if (consumer != null) {
            consumer.accept(stage);
        }
        return this;
    }

    /** Configure the login stage with the given consumer. */
    default PayloadConnection<BASE> login(
            Consumer<PayloadProtocol<FriendlyByteBuf, BASE>> consumer) {
        PayloadProtocol<FriendlyByteBuf, BASE> stage = login();
        if (consumer != null) {
            consumer.accept(stage);
        }
        return this;
    }

    /** Configure the login handler stage with the given consumer. */
    default <CTX, NEWBASE extends SimplePacket<CTX> & CustomPacketPayload> PayloadConnection<BASE> login(
            AttributeKey<CTX> key, Consumer<PayloadHandlerProtocol<FriendlyByteBuf, NEWBASE>> consumer) {
        PayloadHandlerProtocol<FriendlyByteBuf, NEWBASE> stage = login(key);
        if (consumer != null) {
            consumer.accept(stage);
        }
        return this;
    }

    /** Configure the play stage with the given consumer. */
    default PayloadConnection<BASE> play(
            Consumer<PayloadProtocol<RegistryFriendlyByteBuf, BASE>> consumer) {
        PayloadProtocol<RegistryFriendlyByteBuf, BASE> stage = play();
        if (consumer != null) {
            consumer.accept(stage);
        }
        return this;
    }

    /** Configure the play handler stage with the given consumer. */
    default <CTX, NEWBASE extends SimplePacket<CTX> & CustomPacketPayload> PayloadConnection<BASE> play(
            AttributeKey<CTX> key, Consumer<PayloadHandlerProtocol<RegistryFriendlyByteBuf, NEWBASE>> consumer) {
        PayloadHandlerProtocol<RegistryFriendlyByteBuf, NEWBASE> stage = play(key);
        if (consumer != null) {
            consumer.accept(stage);
        }
        return this;
    }

    /** Configure every stage with the given consumer. */
    default PayloadConnection<BASE> any(
            Consumer<PayloadProtocol<FriendlyByteBuf, BASE>> consumer) {
        PayloadProtocol<FriendlyByteBuf, BASE> stage = any();
        if (consumer != null) {
            consumer.accept(stage);
        }
        return this;
    }

    /** Configure every handler stage with the given consumer. */
    default <CTX, NEWBASE extends SimplePacket<CTX> & CustomPacketPayload> PayloadConnection<BASE> any(
            AttributeKey<CTX> key, Consumer<PayloadHandlerProtocol<FriendlyByteBuf, NEWBASE>> consumer) {
        PayloadHandlerProtocol<FriendlyByteBuf, NEWBASE> stage = any(key);
        if (consumer != null) {
            consumer.accept(stage);
        }
        return this;
    }
}
