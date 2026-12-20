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
