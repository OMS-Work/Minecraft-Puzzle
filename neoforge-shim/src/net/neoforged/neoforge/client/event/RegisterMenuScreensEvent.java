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
