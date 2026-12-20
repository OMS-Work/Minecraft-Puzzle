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
