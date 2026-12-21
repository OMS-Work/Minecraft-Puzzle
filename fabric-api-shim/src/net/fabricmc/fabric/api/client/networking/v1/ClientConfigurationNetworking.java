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
package net.fabricmc.fabric.api.client.networking.v1;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Minimal client configuration-phase networking shim. */
public final class ClientConfigurationNetworking {

    public interface ConfigurationPayloadHandler<T extends CustomPacketPayload> {
        void receive(T payload, Context context);
    }

    public interface Context {
        Minecraft client();
    }

    private static final Set<ResourceLocation> RECEIVERS = new HashSet<>();

    @SuppressWarnings("unchecked")
    public static <T extends CustomPacketPayload> boolean registerGlobalReceiver(
            CustomPacketPayload.Type<T> type, ConfigurationPayloadHandler<T> handler) {
        RECEIVERS.add(type.id());
        net.fabricmc.fabric.impl.networking.PayloadChannel.registerServerHandler(type, (payload, context) -> {
            Context clientContext = () -> Minecraft.getInstance();
            handler.receive((T) payload, clientContext);
        });
        return true;
    }

    public static boolean canSend(ResourceLocation id) {
        return false;
    }

    public static boolean canSend(CustomPacketPayload.Type<?> type) {
        return canSend(type.id());
    }

    public static void send(CustomPacketPayload payload) {
    }

    private ClientConfigurationNetworking() {
    }
}