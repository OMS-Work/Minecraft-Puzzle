/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neodemo;

import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** A NeoForge-format mod: config + registry + event. */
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
        System.out.println("[NeoDemo] constructed");
    }
}
