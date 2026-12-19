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
package dev.puzzle.fabdemo;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.world.item.Item;

import java.util.concurrent.atomic.AtomicInteger;

/** A Fabric-format mod using only loader + lifecycle API, to prove the shims work end to end. */
public final class FabDemo implements ModInitializer {

    private static final AtomicInteger TICKS = new AtomicInteger();
    private static boolean payloadSent;
    private static boolean sceneReady;

    @Override
    public void onInitialize() {
        System.out.println("[FabDemo] game dir = " + FabricLoader.getInstance().getGameDir());
        PayloadTypeRegistry.playS2C().register(DemoPayload.TYPE, DemoPayload.CODEC);
        // C2S receiver: the client replies with a hello once the S2C payload lands.
        ServerPlayNetworking.registerGlobalReceiver(DemoPayload.TYPE, (payload, context) -> {
            System.out.println("[FabDemo] got C2S: " + payload.text()
                    + " mainThread=" + Thread.currentThread().getName());
        });
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            System.out.println("[FabDemo] SERVER_STARTED fired");
            // Deterministic scene for Reference Image: flat world, noon, clear, no ticking.
            for (String command : new String[]{
                    "gamerule doDaylightCycle false", "gamerule doWeatherCycle false",
                    "gamerule doMobSpawning false", "gamerule randomTickSpeed 0",
                    "gamerule doFireTick false", "time set 6000", "weather clear 1000000"}) {
                try {
                    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command);
                } catch (Throwable ignored) {
                }
            }
            try {
                RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(
                        Unpooled.buffer(), net.minecraft.core.RegistryAccess.EMPTY);
                ClientboundCustomPayloadPacket.GAMEPLAY_STREAM_CODEC.encode(buffer,
                        new ClientboundCustomPayloadPacket(new DemoPayload("roundtrip")));
                ClientboundCustomPayloadPacket decoded =
                        ClientboundCustomPayloadPacket.GAMEPLAY_STREAM_CODEC.decode(buffer);
                System.out.println("[FabDemo] in-game codec round-trip: "
                        + decoded.payload().getClass().getSimpleName());
            } catch (Throwable t) {
                System.out.println("[FabDemo] in-game codec round-trip failed: " + t);
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (!sceneReady && !server.getPlayerList().getPlayers().isEmpty()) {
                sceneReady = true;
                try {
                    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "gamemode spectator @a");
                    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "tp @a 0.5 -60 0.5 0 0");
                } catch (Throwable ignored) {
                }
            }
            if (!payloadSent && !server.getPlayerList().getPlayers().isEmpty()) {
                payloadSent = true;
                ServerPlayNetworking.send(server.getPlayerList().getPlayers().get(0),
                        new DemoPayload("hello from the server"));
                System.out.println("[FabDemo] sent payload to "
                        + server.getPlayerList().getPlayers().get(0).getName().getString());
            }
            int ticks = TICKS.incrementAndGet();
            if (ticks % 100 == 0) {
                System.out.println("[FabDemo] END_SERVER_TICK " + ticks);
            }
        });
        Registry.register(BuiltInRegistries.ITEM,
                ResourceLocation.fromNamespaceAndPath("fabdemo", "fabric_item"),
                new Item(new Item.Properties()));
        System.out.println("[FabDemo] registered fabric_item directly");
        System.out.println("[FabDemo] initialised");
    }
}
