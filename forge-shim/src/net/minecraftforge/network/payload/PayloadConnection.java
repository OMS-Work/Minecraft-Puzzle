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

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraftforge.network.NetworkProtocol;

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
 * <p><b>诚实限制</b>：带 {@code AttributeKey} 的 handler 协议重载（上游
 * {@code protocol(AttributeKey, NetworkProtocol)}）本轮未实现；仅覆盖普通
 * {@code StreamCodec} 载荷路径。阶段间的握手/配置协商由既有 {@code ChannelHandshake} 承担，
 * 尚未按 {@code NetworkProtocol} 细分。</p>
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

    /** Open a protocol stage and immediately configure it with the given consumer. */
    default <BUF extends FriendlyByteBuf> PayloadConnection<BASE> protocol(
            NetworkProtocol<BUF> protocol, Consumer<PayloadProtocol<BUF, BASE>> consumer) {
        PayloadProtocol<BUF, BASE> stage = protocol(protocol);
        if (consumer != null) {
            consumer.accept(stage);
        }
        return this;
    }

    /** Configuration-stage protocol (FriendlyByteBuf). */
    default PayloadProtocol<FriendlyByteBuf, BASE> configuration() {
        return protocol(NetworkProtocol.CONFIGURATION);
    }

    /** Login-stage protocol (FriendlyByteBuf). */
    default PayloadProtocol<FriendlyByteBuf, BASE> login() {
        return protocol(NetworkProtocol.LOGIN);
    }

    /** Play-stage protocol (RegistryFriendlyByteBuf). */
    default PayloadProtocol<RegistryFriendlyByteBuf, BASE> play() {
        return protocol(NetworkProtocol.PLAY);
    }

    /** Protocol covering every stage (FriendlyByteBuf). */
    default PayloadProtocol<FriendlyByteBuf, BASE> any() {
        return protocol(NetworkProtocol.LOGIN);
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

    /** Configure the login stage with the given consumer. */
    default PayloadConnection<BASE> login(
            Consumer<PayloadProtocol<FriendlyByteBuf, BASE>> consumer) {
        PayloadProtocol<FriendlyByteBuf, BASE> stage = login();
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

    /** Configure every stage with the given consumer. */
    default PayloadConnection<BASE> any(
            Consumer<PayloadProtocol<FriendlyByteBuf, BASE>> consumer) {
        PayloadProtocol<FriendlyByteBuf, BASE> stage = any();
        if (consumer != null) {
            consumer.accept(stage);
        }
        return this;
    }
}
