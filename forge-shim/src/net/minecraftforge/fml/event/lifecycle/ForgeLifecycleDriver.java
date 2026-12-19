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
package net.minecraftforge.fml.event.lifecycle;

import com.google.common.collect.ImmutableList;
import java.lang.reflect.Field;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.color.item.ItemColors;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.world.level.ColorResolver;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModList;

/**
 * Fires Forge's FML lifecycle events on every Forge mod's own bus (the counterpart of the NeoForge
 * {@code LifecycleEventDriver}).
 */
public final class ForgeLifecycleDriver {

    private static boolean fired;

    private ForgeLifecycleDriver() {
    }

    public static synchronized void fire() {
        if (fired) {
            return;
        }
        fired = true;
        boolean client = "client".equals(System.getProperty("puzzle.side"));
        loadConfigs(null);
        // Capability tokens register on the mod bus before common setup (ADR-0003 阶段 E).
        postEach(container -> new RegisterCapabilitiesEvent(container));
        postEach(container -> new FMLCommonSetupEvent(container));
        // Server data-pack reload listeners register on the mod bus right after common setup,
        // mirroring Forge's AddReloadListenerEvent window (ADR-0009 阶段 G 遗留 1).
        postEventEach(container -> new AddReloadListenerEvent());
        postEach(container -> new InterModEnqueueEvent(container));
        postEach(container -> new InterModProcessEvent(container));
        if (!client) {
            postEach(container -> new FMLDedicatedServerSetupEvent(container));
            postEach(container -> new FMLLoadCompleteEvent(container));
        }
        System.out.println("[Puzzle] fired forge lifecycle events (" + (client ? "client" : "server") + ")");
    }

    private static boolean clientSetupDone;

    /**
     * Delivers the setup-stage lifecycle events to a container that was created after the main
     * {@link #fire()} pass (client-only Forge mods are constructed during {@code Minecraft.<init>}).
     * No-op for containers that already existed when {@link #fire()} ran.
     */
    public static synchronized void fireLate(ModContainer container) {
        if (!fired || clientSetupDone || container == null || container.getEventBus() == null) {
            return;
        }
        loadConfigs(container);
        postOne(container, RegisterCapabilitiesEvent::new);
        postOne(container, FMLCommonSetupEvent::new);
        try {
            container.getEventBus().post(new AddReloadListenerEvent());
        } catch (Throwable failure) {
            System.err.println("[Puzzle] forge AddReloadListenerEvent failed for "
                    + container.getModId() + ": " + failure);
        }
        postOne(container, InterModEnqueueEvent::new);
        postOne(container, InterModProcessEvent::new);
        System.out.println("[Puzzle] fired late forge lifecycle events for " + container.getModId());
    }

    /**
     * Loads registered {@code ForgeConfigSpec}s right before the common setup window so mods see
     * their config values (and receive {@code ModConfigEvent.Loading}) before FMLCommonSetupEvent.
     */
    private static void loadConfigs(ModContainer only) {
        try {
            if (only == null) {
                net.minecraftforge.impl.ForgeConfigRegistry.loadAll();
            } else {
                net.minecraftforge.impl.ForgeConfigRegistry.loadFor(only);
            }
        } catch (Throwable failure) {
            System.err.println("[Puzzle] forge config loading failed: " + failure);
        }
    }

    private static void postOne(ModContainer container,
                                java.util.function.Function<ModContainer, ModLifecycleEvent> factory) {
        ModLifecycleEvent event = factory.apply(container);
        try {
            container.getEventBus().post(event);
        } catch (Throwable failure) {
            System.err.println("[Puzzle] forge " + event.getClass().getSimpleName()
                    + " failed for " + container.getModId() + ": " + failure);
        }
    }

    /** Client setup, fired together with the NeoForge client setup hook. */
    public static synchronized void postClientSetup() {
        if (clientSetupDone) {
            return;
        }
        clientSetupDone = true;
        try {
            net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
            net.minecraft.client.Options options = minecraft == null ? null : minecraft.options;
            // Forge fires RegisterKeyMappingsEvent while the client options are assembled; in Puzzle
            // that window is the client setup hook, before FMLClientSetupEvent.
            int keyEvents = postEventEach(container -> new net.minecraftforge.client.event.RegisterKeyMappingsEvent(options));
            if (Boolean.getBoolean("puzzle.debug.events") || Boolean.getBoolean("puzzle.debug.forge")) {
                System.out.println("[Puzzle] forge RegisterKeyMappingsEvent posted to " + keyEvents + " mod bus(es)");
            }
        } catch (Throwable failure) {
            System.err.println("[Puzzle] forge RegisterKeyMappingsEvent failed: " + failure);
        }
        // Same client registration window: colour handlers, particles, menu screens, entity
        // renderers and reload listeners are constructed and posted to each Forge mod bus before
        // FMLClientSetupEvent. The dedicated server may expose no Minecraft instance; every
        // registry lookup below is null-safe, and the stubs tolerate null registries.
        try {
            net.minecraft.client.Minecraft minecraft = clientInstance();
            BlockColors blockColors = minecraft == null ? null : minecraft.getBlockColors();
            ItemColors itemColors = minecraft == null
                    ? null
                    : reflectField(minecraft, "itemColors", ItemColors.class);
            ImmutableList.Builder<ColorResolver> resolvers = ImmutableList.builder();
            ParticleEngine particleEngine = minecraft == null ? null : minecraft.particleEngine;

            postEventEach(container -> new net.minecraftforge.client.event.RegisterColorHandlersEvent.Block(blockColors));
            postEventEach(container -> new net.minecraftforge.client.event.RegisterColorHandlersEvent.Item(itemColors, blockColors));
            postEventEach(container -> new net.minecraftforge.client.event.RegisterColorHandlersEvent.ColorResolvers(resolvers));
            postEventEach(container -> new net.minecraftforge.client.event.RegisterParticleProvidersEvent(particleEngine));
            postEventEach(container -> new net.minecraftforge.client.event.RegisterMenuScreensEvent());
            postEventEach(container -> new net.minecraftforge.client.event.EntityRenderersEvent.RegisterLayerDefinitions());
            postEventEach(container -> new net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers());
            postEventEach(container -> new net.minecraftforge.client.event.EntityRenderersEvent.AddLayers());
            postEventEach(container -> new net.minecraftforge.client.event.RegisterClientReloadListenersEvent());

            if (Boolean.getBoolean("puzzle.debug.events") || Boolean.getBoolean("puzzle.debug.forge")) {
                System.out.println("[Puzzle] forge client registration events posted (colors/particles/menus/renderers/reload listeners)");
            }
        } catch (Throwable failure) {
            System.err.println("[Puzzle] forge client registration events failed: " + failure);
        }
        postEach(container -> new FMLClientSetupEvent(container));
        postEach(container -> new FMLLoadCompleteEvent(container));
    }

    /** @return the current Minecraft instance, or {@code null} when it is unavailable (dedicated server / tests). */
    private static net.minecraft.client.Minecraft clientInstance() {
        try {
            return net.minecraft.client.Minecraft.getInstance();
        } catch (Throwable failure) {
            return null;
        }
    }

    /**
     * Reads a private vanilla field reflectively, mirroring the NeoForge {@code ClientRegistrationDriver}
     * helper. Returns {@code null} when the field cannot be located or cast.
     */
    private static <T> T reflectField(Object target, String name, Class<T> type) {
        if (target == null) {
            return null;
        }
        try {
            Field field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return type.cast(field.get(target));
        } catch (Throwable failure) {
            return null;
        }
    }

    /** Posts an arbitrary (non-lifecycle) event to every Forge mod bus. */
    public static int postEventEach(java.util.function.Function<ModContainer,
            ? extends net.minecraftforge.eventbus.api.Event> factory) {
        int posted = 0;
        for (ModContainer container : ModList.get().getMods()) {
            IEventBus bus = container.getEventBus();
            if (bus == null) {
                continue;
            }
            net.minecraftforge.eventbus.api.Event event = factory.apply(container);
            try {
                bus.post(event);
                posted++;
            } catch (Throwable failure) {
                System.err.println("[Puzzle] forge " + event.getClass().getSimpleName()
                        + " failed for " + container.getModId() + ": " + failure);
            }
        }
        return posted;
    }

    private static void postEach(java.util.function.Function<ModContainer, ModLifecycleEvent> factory) {
        for (ModContainer container : ModList.get().getMods()) {
            IEventBus bus = container.getEventBus();
            if (bus == null) {
                continue;
            }
            ModLifecycleEvent event = factory.apply(container);
            try {
                bus.post(event);
            } catch (Throwable failure) {
                System.err.println("[Puzzle] forge " + event.getClass().getSimpleName()
                        + " failed for " + container.getModId() + ": " + failure);
            }
        }
    }
}
