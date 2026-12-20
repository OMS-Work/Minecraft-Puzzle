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
package net.minecraftforge.common.capabilities;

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
 *
 * <p><b>诚实限制</b>：真实 Forge 还暴露 {@code ENERGY}（{@code IEnergyStorage}）；本 lane 尚未
 * 建模 Forge 能量仓储，故未声明该字段。</p>
 */
public final class ForgeCapabilities {

    /** Standard fluid handler capability (block entity / entity / level context). */
    public static final Capability<IFluidHandler> FLUID_HANDLER;

    /** Fluid handler capability attached to an item stack. */
    public static final Capability<IFluidHandlerItem> FLUID_HANDLER_ITEM;

    /** Standard item handler capability. */
    public static final Capability<IItemHandler> ITEM_HANDLER;

    static {
        FLUID_HANDLER = new Capability<>("ForgeCapabilities.FLUID_HANDLER", IFluidHandler.class, null, null);
        FLUID_HANDLER_ITEM = new Capability<>("ForgeCapabilities.FLUID_HANDLER_ITEM", IFluidHandlerItem.class, null, null);
        ITEM_HANDLER = new Capability<>("ForgeCapabilities.ITEM_HANDLER", IItemHandler.class, null, null);
    }

    private ForgeCapabilities() {
    }
}
