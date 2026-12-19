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
package net.minecraftforge.event;

import java.util.function.Supplier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.common.util.MutableHashedLinkedMap;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

/**
 * Forge creative-tab contents event (1.21.1 shape, fired on mod buses).
 *
 * <p>Vanilla declares {@code CreativeModeTab.TabVisibility} as a protected nested enum (Forge
 * widens it with an access transformer), so the visibility-typed overloads cannot be declared in
 * Java source compiled against the unmodified game jar. The common {@code accept(ItemStack)} /
 * {@code accept(ItemLike)} / {@code accept(Supplier)} surface is provided here; visibility-aware
 * overloads are tracked in {@code docs/FORGE_COMPAT.md}.</p>
 */
public final class BuildCreativeModeTabContentsEvent extends Event implements IModBusEvent {

    private final CreativeModeTab tab;
    private final ResourceKey<CreativeModeTab> tabKey;
    private final CreativeModeTab.ItemDisplayParameters parameters;
    private final MutableHashedLinkedMap<ItemStack, Object> entries;

    public BuildCreativeModeTabContentsEvent(CreativeModeTab tab, ResourceKey<CreativeModeTab> tabKey,
                                             CreativeModeTab.ItemDisplayParameters parameters,
                                             MutableHashedLinkedMap<ItemStack, Object> entries) {
        this.tab = tab;
        this.tabKey = tabKey;
        this.parameters = parameters;
        this.entries = entries == null ? new MutableHashedLinkedMap<>() : entries;
    }

    public CreativeModeTab getTab() {
        return tab;
    }

    public ResourceKey<CreativeModeTab> getTabKey() {
        return tabKey;
    }

    public FeatureFlagSet getFlags() {
        return parameters == null ? FeatureFlagSet.of() : parameters.enabledFeatures();
    }

    public CreativeModeTab.ItemDisplayParameters getParameters() {
        return parameters;
    }

    public boolean hasPermissions() {
        return parameters != null && parameters.hasPermissions();
    }

    public MutableHashedLinkedMap<ItemStack, Object> getEntries() {
        return entries;
    }

    public void accept(ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            entries.put(stack, "PARENT_AND_SEARCH_TABS");
        }
    }

    public void accept(Supplier<? extends ItemLike> item) {
        if (item != null) {
            accept(item.get());
        }
    }

    public void accept(ItemLike item) {
        if (item != null) {
            accept(new ItemStack(item));
        }
    }
}
