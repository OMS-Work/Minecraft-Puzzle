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
package net.neoforged.neoforge.client.extensions.common;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Holder;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidType;

/** Stores client extensions registered through {@link RegisterClientExtensionsEvent}. */
public final class ClientExtensionsRegistry {
    private static final Map<Item, IClientItemExtensions> ITEMS = new IdentityHashMap<>();
    private static final Map<Block, IClientBlockExtensions> BLOCKS = new IdentityHashMap<>();
    private static final Map<FluidType, IClientFluidTypeExtensions> FLUIDS = new IdentityHashMap<>();
    private static final Map<Class<?>, java.lang.reflect.Method> FLUID_TYPE_METHODS = new ConcurrentHashMap<>();

    private ClientExtensionsRegistry() {
    }

    public static void registerItems(IClientItemExtensions extensions, Item... items) {
        if (extensions == null || items == null) {
            return;
        }
        for (Item item : items) {
            if (item != null) {
                ITEMS.put(item, extensions);
            }
        }
    }

    public static void registerItemHolders(IClientItemExtensions extensions, Holder<Item>... items) {
        if (extensions == null || items == null) {
            return;
        }
        for (Holder<Item> holder : items) {
            if (holder != null && holder.value() != null) {
                ITEMS.put(holder.value(), extensions);
            }
        }
    }

    public static void registerBlocks(IClientBlockExtensions extensions, Block... blocks) {
        if (extensions == null || blocks == null) {
            return;
        }
        for (Block block : blocks) {
            if (block != null) {
                BLOCKS.put(block, extensions);
            }
        }
    }

    public static void registerFluidTypes(IClientFluidTypeExtensions extensions, FluidType... types) {
        if (extensions == null || types == null) {
            return;
        }
        for (FluidType type : types) {
            if (type != null) {
                FLUIDS.put(type, extensions);
            }
        }
    }

    public static void registerFluidTypeHolders(IClientFluidTypeExtensions extensions, Holder<FluidType>... types) {
        if (extensions == null || types == null) {
            return;
        }
        for (Holder<FluidType> holder : types) {
            if (holder != null && holder.value() != null) {
                FLUIDS.put(holder.value(), extensions);
            }
        }
    }

    public static IClientItemExtensions item(Item item) {
        IClientItemExtensions extensions = item == null ? null : ITEMS.get(item);
        return extensions == null ? IClientItemExtensions.DEFAULT : extensions;
    }

    public static IClientBlockExtensions block(BlockState state) {
        IClientBlockExtensions extensions = state == null ? null : BLOCKS.get(state.getBlock());
        return extensions == null ? IClientBlockExtensions.DEFAULT : extensions;
    }

    public static IClientFluidTypeExtensions fluid(FluidType type) {
        IClientFluidTypeExtensions extensions = type == null ? null : FLUIDS.get(type);
        return extensions == null ? IClientFluidTypeExtensions.DEFAULT : extensions;
    }

    public static FluidType fluidType(Fluid fluid) {
        if (fluid == null) {
            return FluidType.defaultType();
        }
        try {
            java.lang.reflect.Method method = FLUID_TYPE_METHODS.computeIfAbsent(fluid.getClass(), type -> {
                try {
                    return type.getMethod("getFluidType");
                } catch (NoSuchMethodException failure) {
                    return null;
                }
            });
            if (method != null) {
                Object value = method.invoke(fluid);
                if (value instanceof FluidType type) {
                    return type;
                }
            }
        } catch (Throwable ignored) {
        }
        return FluidType.defaultType();
    }

    public static int itemCount() {
        return ITEMS.size();
    }

    public static int blockCount() {
        return BLOCKS.size();
    }

    public static int fluidCount() {
        return FLUIDS.size();
    }
}
