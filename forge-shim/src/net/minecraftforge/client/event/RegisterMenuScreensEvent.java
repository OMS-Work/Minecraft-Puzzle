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
package net.minecraftforge.client.event;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.network.chat.Component;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

/**
 * Client menu-screen registration event (1.21.1 shape).
 *
 * <p>Forge 1.21.1 upstream has no dedicated menu-screen event; this shape mirrors the Puzzle
 * NeoForge shim {@code net.neoforged.neoforge.client.event.RegisterMenuScreensEvent} so mods that
 * register a screen constructor against a {@link MenuType} resolve. The reflective vanilla
 * {@code MenuScreens.SCREENS} map write is reused from that shim; the event is posted to each Forge
 * mod bus from the client setup window in {@code ForgeLifecycleDriver.postClientSetup()}.</p>
 */
public class RegisterMenuScreensEvent extends Event implements IModBusEvent {

    private final net.neoforged.neoforge.client.event.RegisterMenuScreensEvent delegate =
            new net.neoforged.neoforge.client.event.RegisterMenuScreensEvent();

    /**
     * Vanilla's {@code ScreenConstructor} interface is package-private in the Mojang jar, so the
     * overload accepting it here also exposes an {@link Object} parameter; the NeoForge compat
     * patch rewrites that descriptor to the exact vanilla descriptor at load time.
     */
    public void register(MenuType<?> type, Object constructor) {
        delegate.register(type, constructor);
    }

    /** Puts a mod's constructor straight into vanilla's menu screen map. */
    public static void registerRaw(Object type, Object constructor) {
        net.neoforged.neoforge.client.event.RegisterMenuScreensEvent.registerRaw(type, constructor);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public <T extends Screen, M extends AbstractContainerMenu> void register(
            MenuType<? extends M> type, ScreenConstructor<T, M> constructor) {
        delegate.register(type, constructor);
    }

    /** Screen constructor for a menu type, matching vanilla's {@code MenuScreens.ScreenConstructor}. */
    public interface ScreenConstructor<T extends Screen, M extends AbstractContainerMenu> {
        T create(M menu, Inventory inventory, Component title);
    }
}
