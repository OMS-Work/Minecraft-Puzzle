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
package net.neoforged.neoforge.common.extensions;

import java.lang.reflect.Constructor;
import java.lang.reflect.Proxy;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.network.IContainerFactory;

/** Menu types that carry extra opening data (NeoForge's patched {@link MenuType}). */
public interface IMenuTypeExtension<T extends AbstractContainerMenu> {

    @SuppressWarnings({"unchecked", "rawtypes"})
    static <T extends AbstractContainerMenu> MenuType<T> create(IContainerFactory<T> factory) {
        try {
            Class<?> supplierType = Class.forName("net.minecraft.world.inventory.MenuType$MenuSupplier");
            Object supplier = Proxy.newProxyInstance(IMenuTypeExtension.class.getClassLoader(),
                    new Class<?>[]{supplierType}, (proxy, method, args) -> {
                        if ("create".equals(method.getName()) && args != null && args.length == 2) {
                            return factory.create((Integer) args[0], (Inventory) args[1], (RegistryFriendlyByteBuf) null);
                        }
                        if ("toString".equals(method.getName())) {
                            return "puzzle-menu-supplier";
                        }
                        if ("hashCode".equals(method.getName())) {
                            return System.identityHashCode(proxy);
                        }
                        if ("equals".equals(method.getName())) {
                            return proxy == args[0];
                        }
                        return null;
                    });
            Constructor<MenuType> constructor = MenuType.class.getDeclaredConstructor(supplierType,
                    FeatureFlagSet.class);
            constructor.setAccessible(true);
            return constructor.newInstance(supplier, FeatureFlagSet.of());
        } catch (Throwable failure) {
            throw new IllegalStateException("could not create a NeoForge menu type", failure);
        }
    }

    T create(int windowId, Inventory inventory, RegistryFriendlyByteBuf data);
}
