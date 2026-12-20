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
package net.minecraftforge.network.payload.handler;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraftforge.network.payload.PayloadConnection;
import net.minecraftforge.network.simple.BaseProtocol;

import java.util.function.Consumer;

/**
 * Forge 1.21.1 {@code PayloadHandlerProtocol}（handler 协议阶段 ↔ 方向流形状）。
 *
 * <p>对齐上游 {@code net.minecraftforge.network.payload.handler.PayloadHandlerProtocol}：
 * 继承 {@link BaseProtocol} 的方向流入口（clientbound / serverbound / bidirectional），
 * 同时仍是 {@link PayloadConnection}，可继续切换阶段。与普通 {@code PayloadProtocol}
 * 的区别：本阶段绑定一个 {@code AttributeKey<CTX>}，载荷须实现
 * {@code SimplePacket<CTX>}，入站时回调其 {@code handle(CTX, Context)}。</p>
 *
 * @param <BUF>  buffer type carried by the protocol
 * @param <BASE> base payload type carried by the protocol
 */
public interface PayloadHandlerProtocol<BUF extends FriendlyByteBuf, BASE extends CustomPacketPayload>
        extends BaseProtocol<PayloadHandlerFlow<BUF, BASE>, PayloadHandlerProtocol<BUF, BASE>>,
        PayloadConnection<BASE> {

    @Override
    default PayloadHandlerProtocol<BUF, BASE> flow(PacketFlow direction,
                                                   Consumer<PayloadHandlerFlow<BUF, BASE>> consumer) {
        PayloadHandlerFlow<BUF, BASE> flow = flow(direction);
        if (consumer != null) {
            consumer.accept(flow);
        }
        return this;
    }
}
