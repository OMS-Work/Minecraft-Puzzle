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
package net.fabricmc.fabric.api.networking.v1;

import net.fabricmc.fabric.impl.networking.PayloadChannel;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Accepts payload registrations and remembers their codecs. */
public interface PayloadTypeRegistry {

    PayloadTypeRegistry S2C = new Simple();
    PayloadTypeRegistry C2S = new Simple();
    PayloadTypeRegistry CONFIGURATION_S2C = new Simple();
    PayloadTypeRegistry CONFIGURATION_C2S = new Simple();

    static PayloadTypeRegistry playS2C() {
        return S2C;
    }

    static PayloadTypeRegistry playC2S() {
        return C2S;
    }

    static PayloadTypeRegistry configurationS2C() {
        return CONFIGURATION_S2C;
    }

    static PayloadTypeRegistry configurationC2S() {
        return CONFIGURATION_C2S;
    }

    CustomPacketPayload.TypeAndCodec register(CustomPacketPayload.Type type, StreamCodec codec);

    final class Simple implements PayloadTypeRegistry {
        @Override
        public CustomPacketPayload.TypeAndCodec register(CustomPacketPayload.Type type, StreamCodec codec) {
            PayloadChannel.registerCodec(type, codec);
            return new CustomPacketPayload.TypeAndCodec(type, codec);
        }
    }
}
