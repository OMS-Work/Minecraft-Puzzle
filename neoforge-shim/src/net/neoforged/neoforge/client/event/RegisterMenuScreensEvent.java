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

    /** NeoForge signature: {@code register(MenuType, MenuScreens.ScreenConstructor)}. */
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
