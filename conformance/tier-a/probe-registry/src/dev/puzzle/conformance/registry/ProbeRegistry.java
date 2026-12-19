/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.conformance.registry;

import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.ForgeRegistryBridge;
import net.minecraftforge.registries.RegistryObject;

/**
 * Tier A probe: DeferredRegister / RegistryObject registration and registry freeze.
 *
 * <p>Registers a probe item through the Forge deferred register, then resolves it back from the
 * shared registry after the registration window, exercising the freeze/flush path.</p>
 */
@Mod("probe-registry")
public final class ProbeRegistry {

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, "probe-registry");

    public static final RegistryObject<Item> PROBE_ITEM =
            ITEMS.register("probe_item", () -> new Item(new Item.Properties()));

    public ProbeRegistry() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(modBus);
        if (ForgeRegistryBridge.enabled()) {
            // P4 阶段 D delegation evidence: a duplicate key keeps the first staged entry.
            ITEMS.register("probe_item", () -> new Item(new Item.Properties()));
        }
        modBus.addListener(this::commonSetup);
        System.out.println("[probe-registry] constructed");
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        boolean present = PROBE_ITEM.isPresent();
        Item resolved = ForgeRegistries.ITEMS.getValue(PROBE_ITEM.getId());
        System.out.println("[probe-registry] item present=" + present + " resolved=" + resolved);
        System.out.println("[probe-registry] family delegation="
                + (ForgeRegistryBridge.enabled() ? "enabled" : "disabled")
                + " frozen=" + ForgeRegistryBridge.frozen()
                + " staged=" + ForgeRegistryBridge.stagedCount()
                + " landed=" + ForgeRegistryBridge.landedCount()
                + " snapshot=" + ForgeRegistryBridge.snapshotSize());
        if (ForgeRegistryBridge.enabled()) {
            boolean rejected = false;
            try {
                ITEMS.register("late_item", () -> new Item(new Item.Properties()));
            } catch (IllegalStateException expected) {
                rejected = true;
            }
            System.out.println("[probe-registry] postFreezeRejected=" + rejected);
        }
    }
}
