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
package net.neoforged.fml.event.lifecycle;

import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;

/** Fires the FML lifecycle events on every mod's bus. */
public final class LifecycleEventDriver {

    private LifecycleEventDriver() {
    }

    public static void fire() {
        boolean client = "client".equals(System.getProperty("puzzle.side"));
        int before = count();
        // NeoForge fires this while mods are still being constructed, before setup: datapack registries must exist before any world (and its data packs) is loaded.
        net.neoforged.neoforge.registries.DataPackRegistryDriver.fire();
        net.neoforged.neoforge.registries.DataPackRegistryDriver.inject();
        if (Boolean.getBoolean("puzzle.debug.events")) {
            int total = 0;
            for (ModContainer container : ModList.get().getMods()) {
                IEventBus bus = container.getEventBus();
                if (bus instanceof net.neoforged.bus.api.EventBus concrete) {
                    int listeners = concrete.listenerCount(FMLCommonSetupEvent.class);
                    if (listeners > 0) {
                        System.out.println("[Puzzle] common setup listeners: " + container.getModId()
                                + "=" + listeners);
                    }
                    total += listeners;
                }
            }
            System.out.println("[Puzzle] common setup listener total: " + total + " across "
                    + ModList.get().getMods().size() + " containers");
        }
        post(new FMLCommonSetupEvent());
        // NeoForge asks mods for their entity attribute suppliers once entity types are known; without this every modded LivingEntity is created with a null AttributeSupplier.
        post(new net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent());
        post(new net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent());
        net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent.applyAll();
        addDefaultNeoForgeAttributes();
        post(new InterModEnqueueEvent());
        post(new InterModProcessEvent());
        if (!client) {
            post(new FMLDedicatedServerSetupEvent());
            // Payload handlers are registered after the side setup events: mods such as XaeroLib only freeze their packet registries in a task deferred from dedicated server setup.
            post(new net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent());
            // On the client, FMLLoadCompleteEvent is deferred until after FMLClientSetupEvent: libraries such as owo freeze their registries on load-complete, and client setup (e.g.
            post(new FMLLoadCompleteEvent());
        }
        net.neoforged.neoforge.common.world.poi.PoiTypeExtender.extendPoiTypes();
        System.out.println("[Puzzle] fired lifecycle events (" + (client ? "client" : "server") + ")");
    }

    private static boolean clientSetupDone;

    /** Client setup + renderer registration, fired from inside {@code Minecraft.<init>}. */
    public static synchronized void postClientSetup() {
        if (clientSetupDone) {
            return;
        }
        clientSetupDone = true;
        if (Boolean.getBoolean("puzzle.debug.events")) {
            int total = 0;
            for (ModContainer container : ModList.get().getMods()) {
                IEventBus bus = container.getEventBus();
                if (bus instanceof net.neoforged.bus.api.EventBus concrete) {
                    int count = concrete.listenerCount(FMLClientSetupEvent.class);
                    if (count > 0) {
                        System.out.println("[Puzzle] client setup listeners: " + container.getModId() + "=" + count);
                    }
                    total += count;
                }
            }
            System.out.println("[Puzzle] client setup listener total: " + total);
        }
        post(new FMLClientSetupEvent());
        net.neoforged.neoforge.registries.DeferredRegister.flushAll();
        post(new net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent());
        post(new net.neoforged.neoforge.client.event.RegisterMenuScreensEvent());
        net.neoforged.neoforge.client.event.ClientRegistrationDriver.fire();
        if (Boolean.getBoolean("puzzle.debug.menu")) {
            try {
                Class<?> screensClass = Class.forName("net.minecraft.client.gui.screens.MenuScreens");
                java.lang.reflect.Field f = screensClass.getDeclaredField("SCREENS");
                f.setAccessible(true);
                java.util.Map<?, ?> screens = (java.util.Map<?, ?>) f.get(null);
                System.out.println("[Puzzle] registered menu screens: " + screens.size());
            } catch (Throwable ignore) {
            }
        }
        net.neoforged.neoforge.client.event.ClientReloadListeners.flush();
        net.neoforged.neoforge.client.event.EntityRenderersDriver.fire();
        net.neoforged.neoforge.client.event.ClientReloadListeners.flush();
        post(new FMLLoadCompleteEvent());
        net.neoforged.neoforge.registries.DeferredRegister.flushAll();
    }

    /** Mirrors NeoForge, which exposes swim speed on every living entity. */
    private static void addDefaultNeoForgeAttributes() {
        net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent.addForAll(
                net.neoforged.neoforge.common.NeoForgeMod.SWIM_SPEED, 1.0);
        net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent.applyAll();
    }

    private static int count() {
        return ModList.get().getMods().size();
    }

    private static void post(Event event) {
        postToModBuses(event);
    }

    /** Posts an event to every mod's own event bus. */
    public static void postToModBuses(Event event) {
        for (ModContainer container : ModList.get().getMods()) {
            IEventBus bus = container.getEventBus();
            if (bus == null) {
                continue;
            }
            try {
                bus.post(event);
            } catch (Throwable failure) {
                System.err.println("[Puzzle] " + event.getClass().getSimpleName() + " failed for "
                        + container.getModId() + ": " + failure);
            }
        }
    }
}
