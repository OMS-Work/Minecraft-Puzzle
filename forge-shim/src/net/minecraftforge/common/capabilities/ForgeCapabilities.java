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
package net.minecraftforge.common.capabilities;

import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.items.IItemHandler;

/**
 * Built-in Forge capability tokens (Forge 1.21.1 {@code ForgeCapabilities}).
 *
 * <p>Tokens are singletons: providers match a request by token identity ({@code capability ==
 * ForgeCapabilities.ITEM_HANDLER}). The static descriptors carry no default provider; instances
 * are resolved from the providers attached to the owning object through the capability bridge
 * ({@code CapabilityAttachBridge.resolve}).</p>
 */
public final class ForgeCapabilities {

    /** Standard fluid handler capability (block entity / entity / level context). */
    public static final Capability<IFluidHandler> FLUID_HANDLER;

    /** Fluid handler capability attached to an item stack. */
    public static final Capability<IFluidHandlerItem> FLUID_HANDLER_ITEM;

    /** Standard item handler capability. */
    public static final Capability<IItemHandler> ITEM_HANDLER;

    /** Standard energy handler capability (Forge {@code IEnergyStorage}). */
    public static final Capability<IEnergyStorage> ENERGY;

    static {
        FLUID_HANDLER = new Capability<>("ForgeCapabilities.FLUID_HANDLER", IFluidHandler.class, null, null);
        FLUID_HANDLER_ITEM = new Capability<>("ForgeCapabilities.FLUID_HANDLER_ITEM", IFluidHandlerItem.class, null, null);
        ITEM_HANDLER = new Capability<>("ForgeCapabilities.ITEM_HANDLER", IItemHandler.class, null, null);
        ENERGY = new Capability<>("ForgeCapabilities.ENERGY", IEnergyStorage.class, null, null);
    }

    private ForgeCapabilities() {
    }
}
