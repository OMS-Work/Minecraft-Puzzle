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
package net.neodemo;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.DirectionalPayloadHandler;
import net.neoforged.neoforge.network.registration.NeoForgePayloads;
import net.neoforged.neoforge.registries.DeferredRegister;

/** A NeoForge-format mod: config + registry + event + a live C2S/S2C payload round trip. */
@Mod("neodemo")
public final class NeoDemo {

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.ConfigValue<Boolean> ENABLED;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        ENABLED = builder.comment("是否启用示例功能").define("enabled", true);
        SPEC = builder.build();
    }

    public NeoDemo(IEventBus bus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, SPEC);
        DeferredRegister.Items items = DeferredRegister.createItems("neodemo");
        items.register("puzzle_test_item", () -> new Item(new Item.Properties()));
        NeoForge.EVENT_BUS.addListener(ServerStartedEvent.class,
                event -> System.out.println("[NeoDemo] server started, enabled=" + ENABLED.get()));

        // Register the payload codec + directional handler through the shared NeoForge registry.
        NeoForgePayloads.register(NeoDemoPayload.TYPE, NeoDemoPayload.CODEC,
                new DirectionalPayloadHandler<>(NeoDemo::onClient, NeoDemo::onServer));

        // Server pushes an S2C hello once a player logs in; the client replies C2S on receipt.
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedInEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                PacketDistributor.sendToPlayer(player, new NeoDemoPayload("hello from the server"));
            }
        });
        System.out.println("[NeoDemo] constructed");
    }

    /** Client-side handler: log the S2C payload on the client main thread and reply C2S. */
    private static void onClient(NeoDemoPayload payload,
            net.neoforged.neoforge.network.handling.IPayloadContext context) {
        System.out.println("[NeoDemo] received S2C: " + payload.text()
                + " mainThread=" + Thread.currentThread().getName());
        context.reply(new NeoDemoPayload("client-hello"));
    }

    /** Server-side handler: log the C2S payload on the server main thread. */
    private static void onServer(NeoDemoPayload payload,
            net.neoforged.neoforge.network.handling.IPayloadContext context) {
        System.out.println("[NeoDemo] got C2S: " + payload.text()
                + " mainThread=" + Thread.currentThread().getName());
    }
}
