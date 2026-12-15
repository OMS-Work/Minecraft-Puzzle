/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
