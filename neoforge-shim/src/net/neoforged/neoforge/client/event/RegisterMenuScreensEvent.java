/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.event;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

/** Client menu-screen registration event. */
public class RegisterMenuScreensEvent extends Event implements IModBusEvent {

    public interface ScreenConstructor<T extends Screen, M extends AbstractContainerMenu> {
        T create(M menu, net.minecraft.world.entity.player.Inventory inventory,
                 net.minecraft.network.chat.Component title);
    }

    /**
     * NeoForge signature: {@code register(MenuType, MenuScreens.ScreenConstructor)}. The nested
     * vanilla interface is package-private in the Mojang jar so the shim cannot name it here;
     * {@code MenuScreensEventCompat} rewrites this method's {@code Object} descriptor to the exact
     * NeoForge descriptor at load time.
     */
    public void register(MenuType<?> type, Object constructor) {
        registerRaw(type, constructor);
    }

    /** Puts a mod's constructor straight into vanilla's menu screen map. */
    public static void registerRaw(Object type, Object constructor) {
        try {
            Class<?> screensClass = Class.forName("net.minecraft.client.gui.screens.MenuScreens");
            java.lang.reflect.Field screensField = screensClass.getDeclaredField("SCREENS");
            screensField.setAccessible(true);
            @SuppressWarnings("unchecked")
            java.util.Map<Object, Object> screens = (java.util.Map<Object, Object>) screensField.get(null);
            screens.put(type, constructor);
        } catch (Throwable failure) {
            System.err.println("[Puzzle] RegisterMenuScreensEvent.register failed: " + failure);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public <T extends Screen, M extends AbstractContainerMenu> void register(
            MenuType<? extends M> type, ScreenConstructor<T, M> constructor) {
        try {
            Class<?> screensClass = Class.forName("net.minecraft.client.gui.screens.MenuScreens");
            Class<?> screenConstructorClass = null;
            for (Class<?> nested : screensClass.getDeclaredClasses()) {
                if ("ScreenConstructor".equals(nested.getSimpleName())) {
                    screenConstructorClass = nested;
                    break;
                }
            }
            if (screenConstructorClass == null) {
                throw new IllegalStateException("ScreenConstructor not found");
            }
            java.lang.reflect.Field screensField = screensClass.getDeclaredField("SCREENS");
            screensField.setAccessible(true);
            java.util.Map<MenuType<?>, Object> screens =
                    (java.util.Map<MenuType<?>, Object>) screensField.get(null);
            Object adapted = java.lang.reflect.Proxy.newProxyInstance(
                    screenConstructorClass.getClassLoader(),
                    new Class<?>[]{screenConstructorClass},
                    (proxy, method, args) -> {
                        if ("create".equals(method.getName())) {
                            return constructor.create((M) args[0],
                                    (net.minecraft.world.entity.player.Inventory) args[1],
                                    (net.minecraft.network.chat.Component) args[2]);
                        }
                        if ("hashCode".equals(method.getName())) {
                            return System.identityHashCode(proxy);
                        }
                        if ("equals".equals(method.getName())) {
                            return proxy == args[0];
                        }
                        if ("toString".equals(method.getName())) {
                            return "puzzle-screen-constructor";
                        }
                        return null;
                    });
            screens.put(type, adapted);
        } catch (Throwable failure) {
            System.err.println("[Puzzle] RegisterMenuScreensEvent.register failed: " + failure);
        }
    }
}
