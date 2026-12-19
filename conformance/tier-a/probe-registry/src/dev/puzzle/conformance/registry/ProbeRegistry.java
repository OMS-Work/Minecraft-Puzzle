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
            // Family delegation evidence: a duplicate key keeps the first staged entry.
            ITEMS.register("probe_item", () -> new Item(new Item.Properties()));
        }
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
