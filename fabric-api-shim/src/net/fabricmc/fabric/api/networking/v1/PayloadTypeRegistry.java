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
