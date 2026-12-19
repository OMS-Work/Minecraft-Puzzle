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
package net.neoforged.impl;

import net.neoforged.bus.api.EventBus;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;

import java.lang.reflect.Constructor;

/** Creates a NeoForge mod instance with its own mod event bus (loaded by the game class loader). */
public final class NeoForgeLoaderSupport {

    private NeoForgeLoaderSupport() {
    }

    /** Registers {@code @EventBusSubscriber} classes that NeoForge would auto-subscribe. */
    public static void registerSubscribers(ClassLoader loader, String modId,
            java.util.List<String> names) {
        if (names == null || names.isEmpty()) {
            return;
        }
        IEventBus bus = ModList.get().getModContainerById(modId)
                .map(ModContainer::getEventBus)
                .orElse(null);
        if (bus == null) {
            return;
        }
        int registered = 0;
        for (String name : names) {
            try {
                Class<?> type;
                try {
                    type = Class.forName(name, false, loader);
                } catch (ClassNotFoundException missing) {
                    continue;
                }
                if (type.isInterface()) {
                    continue;
                }
                // NeoForge routes @EventBusSubscriber by its bus() annotation: explicit Bus.MOD subscribers listen on the mod's own bus; default (Bus.GAME) subscribers listen on the shared game bus, but NeoForge also…
                boolean gameBus = true;
                try {
                    EventBusSubscriber annotation = type.getAnnotation(EventBusSubscriber.class);
                    if (annotation != null) {
                        gameBus = annotation.bus() == EventBusSubscriber.Bus.GAME;
                    }
                } catch (Throwable ignored) {
                    // annotation not present or class not yet loadable; treat as game bus (NeoForge default)
                }
                boolean modBus = !gameBus || hasModBusListener(type);
                Object instance = null;
                try {
                    java.lang.reflect.Constructor<?> constructor = type.getDeclaredConstructor();
                    constructor.setAccessible(true);
                    instance = constructor.newInstance();
                } catch (Throwable ignored) {
                    // static-only subscriber
                }
                if (gameBus) {
                    attach(NeoForge.EVENT_BUS, type, instance);
                }
                if (modBus) {
                    attach(bus, type, instance);
                }
                registered++;
            } catch (Throwable failure) {
                System.out.println("[Puzzle] subscriber " + name + " failed: " + failure);
            }
        }
        if (registered > 0) {
            System.out.println("[Puzzle] registered " + registered + " event subscriber class(es) for " + modId);
        }
    }

    private static void attach(IEventBus target, Class<?> type, Object instance) {
        if (instance != null) {
            target.register(instance);
        } else if (target instanceof EventBus eventBus) {
            eventBus.registerStatic(type);
        }
    }

    /** True when any {@code @SubscribeEvent} method takes a mod-bus event type. */
    private static boolean hasModBusListener(Class<?> type) {
        for (Class<?> current = type; current != null && current != Object.class;
                current = current.getSuperclass()) {
            for (java.lang.reflect.Method method : current.getDeclaredMethods()) {
                if (!method.isAnnotationPresent(net.neoforged.bus.api.SubscribeEvent.class)) {
                    continue;
                }
                Class<?>[] parameters = method.getParameterTypes();
                if (parameters.length >= 1
                        && net.neoforged.fml.event.IModBusEvent.class.isAssignableFrom(parameters[0])) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Every mod event bus created so far (identity set); lifecycle drivers post to all of them. */
    private static final java.util.Set<net.neoforged.bus.api.IEventBus> ALL_BUSES =
            java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());

    public static java.util.Set<net.neoforged.bus.api.IEventBus> allEventBuses() {
        java.util.Set<net.neoforged.bus.api.IEventBus> buses =
                java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (net.neoforged.fml.ModContainer container : net.neoforged.fml.ModList.get().getMods()) {
            net.neoforged.bus.api.IEventBus bus = container.getEventBus();
            if (bus != null) {
                buses.add(bus);
            }
        }
        buses.addAll(ALL_BUSES);
        buses.add(net.neoforged.neoforge.common.NeoForge.EVENT_BUS);
        return buses;
    }

    public static Object instantiate(String className, ClassLoader loader, String modId) throws Exception {
        Class<?> type = Class.forName(className, true, loader);
        if (Boolean.getBoolean("puzzle.debug.events")) { System.out.println("[Puzzle] neo instantiate " + className); }
        // One bus per mod: the main entrypoint and a client-only entrypoint must share it, otherwise listeners registered by the client entrypoint never receive the lifecycle events we post.
        ModContainer existing = ModList.get().getModContainerById(modId).orElse(null);
        EventBus bus;
        ModContainer container;
        if (existing instanceof net.neoforged.fml.javafmlmod.FMLModContainer fml
                && fml.getEventBus() instanceof EventBus shared) {
            bus = shared;
            container = fml;
        } else {
            bus = new EventBus();
            ALL_BUSES.add(bus);
            container = new net.neoforged.fml.javafmlmod.FMLModContainer(modId, bus);
            ModList.replace(modId, container);
        }
        container.setEventBus(bus);
        net.neoforged.fml.ModLoadingContext.setActiveContainer(container);
        for (Constructor<?> constructor : type.getConstructors()) {
            Class<?>[] parameters = constructor.getParameterTypes();
            Object[] arguments = new Object[parameters.length];
            boolean supported = true;
            for (int i = 0; i < parameters.length; i++) {
                if (IEventBus.class.isAssignableFrom(parameters[i])) {
                    arguments[i] = bus;
                } else if (parameters[i].isInstance(container)) {
                    arguments[i] = container;
                } else if (net.neoforged.fml.javafmlmod.FMLModContainer.class.isAssignableFrom(parameters[i])) {
                    arguments[i] = new net.neoforged.fml.javafmlmod.FMLModContainer(modId, bus);
                } else if (parameters[i].getName().equals("net.neoforged.api.distmarker.Dist")) {
                    Class<?> dist = Class.forName(parameters[i].getName(), true,
                            parameters[i].getClassLoader());
                    arguments[i] = Enum.valueOf((Class) dist,
                            "client".equals(System.getProperty("puzzle.side")) ? "CLIENT" : "SERVER");
                } else if (ModContainer.class.isAssignableFrom(parameters[i])) {
                    arguments[i] = container;
                } else {
                    supported = false;
                    break;
                }
            }
            if (supported) {
                Object instance = constructor.newInstance(arguments);
                bus.post(new net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent());
                // RegisterPayloadHandlersEvent is fired later, after FMLCommonSetupEvent, mirroring NeoForge: mods such as XaeroLib freeze their packet registry during common setup and iterate it when payload…
                return instance;
            }
        }
        var noArg = type.getDeclaredConstructor();
        noArg.setAccessible(true);
        return noArg.newInstance();
    }
}
