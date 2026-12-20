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
package dev.puzzle.conformance.registry;

import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.ForgeRegistryBridge;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryObject;

/**
 * Tier A probe: DeferredRegister / RegistryObject registration and registry freeze.
 *
 * <p>Registers a probe item through the Forge deferred register, then resolves it back from the
 * shared registry after the registration window, exercising the family RegistryService
 * STAGED→land→freeze path (the only path after the round8 P5 cleanup).</p>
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
        // Family delegation evidence: a duplicate key keeps the first staged entry.
        ITEMS.register("probe_item", () -> new Item(new Item.Properties()));
        modBus.addListener(this::onRegisterEvent);
        modBus.addListener(this::commonSetup);
        System.out.println("[probe-registry] constructed");
    }

    private void onRegisterEvent(RegisterEvent event) {
        IForgeRegistry<Item> registry = event.getForgeRegistry();
        System.out.println("[probe-registry] forgeRegistry="
                + (registry != null ? "non-null" : "null"));
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        boolean present = PROBE_ITEM.isPresent();
        Item resolved = ForgeRegistries.ITEMS.getValue(PROBE_ITEM.getId());
        System.out.println("[probe-registry] item present=" + present + " resolved=" + resolved);
        System.out.println("[probe-registry] family delegation=enabled"
                + " frozen=" + ForgeRegistryBridge.frozen()
                + " staged=" + ForgeRegistryBridge.stagedCount()
                + " landed=" + ForgeRegistryBridge.landedCount()
                + " snapshot=" + ForgeRegistryBridge.snapshotSize());
        boolean rejected = false;
        try {
            ITEMS.register("late_item", () -> new Item(new Item.Properties()));
        } catch (IllegalStateException expected) {
            rejected = true;
        }
        System.out.println("[probe-registry] postFreezeRejected=" + rejected);
    }
}