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
package net.neoforged.neoforge.event;

import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

import java.util.Collection;
import java.util.List;

/** Fired on the mod event bus to let mods add items to a creative mode tab. */
public class BuildCreativeModeTabContentsEvent extends Event implements IModBusEvent {

    private final CreativeModeTab tab;
    private final FeatureFlagSet flags;
    private final List<ItemStack> contents;
    private CreativeModeTab.ItemDisplayParameters parameters;

    public BuildCreativeModeTabContentsEvent(CreativeModeTab tab, FeatureFlagSet flags, List<ItemStack> contents) {
        this.tab = tab;
        this.flags = flags;
        this.contents = contents;
    }

    /** NeoForge reports whether the player may see this tab; Puzzle exposes every tab. */
    public it.unimi.dsi.fastutil.objects.ObjectSortedSet<ItemStack> getSearchEntries() {
        return sortedView(contents);
    }

    /** Entries of the parent tab; Puzzle has no parent chain, so this is always empty. */
    public it.unimi.dsi.fastutil.objects.ObjectSortedSet<ItemStack> getParentEntries() {
        return sortedView(List.of());
    }

    /** Legacy alias kept for older shim users. */
    public it.unimi.dsi.fastutil.objects.ObjectSortedSet<ItemStack> emptySortedEntries() {
        return sortedView(List.of());
    }

    public boolean hasPermissions() {
        return true;
    }

    /** NeoForge exposes the display parameters used to build this tab. */
    public CreativeModeTab.ItemDisplayParameters getParameters() {
        if (parameters == null) {
            try {
                parameters = new CreativeModeTab.ItemDisplayParameters(
                        flags, true, RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
            } catch (Throwable failure) {
                parameters = null;
            }
        }
        return parameters;
    }

    public CreativeModeTab getTab() {
        return tab;
    }

    public FeatureFlagSet getFlags() {
        return flags;
    }

    public ResourceKey<CreativeModeTab> getTabKey() {
        return BuiltInRegistries.CREATIVE_MODE_TAB.getResourceKey(tab).orElse(null);
    }

    /** Adds an item to the end of this tab. */
    public void remove(ItemStack stack) {
        if (stack != null) {
            contents.removeIf(existing -> ItemStack.isSameItemSameComponents(existing, stack));
        }
    }

    public void accept(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        // A block item whose block failed to register has a null block; rendering it crashes the item renderer, so it must never enter a creative page.
        if (stack.getItem() instanceof net.minecraft.world.item.BlockItem blockItem
                && blockItem.getBlock() == null) {
            return;
        }
        contents.add(stack);
    }

    /** NeoForge overload: {@code accept(ItemLike)} adds the item's default stack. */
    public void accept(net.minecraft.world.level.ItemLike item) {
        if (item != null) {
            accept(new ItemStack(item));
        }
    }

    /** NeoForge overload: {@code accept(Supplier<ItemLike>)} adds the item's default stack. */
    public void accept(java.util.function.Supplier<? extends net.minecraft.world.level.ItemLike> supplier) {
        if (supplier != null) {
            accept(supplier.get());
        }
    }

    public void acceptAll(Collection<ItemStack> stacks) {
        if (stacks != null) {
            for (ItemStack stack : stacks) {
                accept(stack);
            }
        }
    }

    public void insertFirst(ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            contents.add(0, stack);
        }
    }

    public void insertBefore(ItemStack existing, ItemStack stack) {
        insertRelative(existing, stack, false);
    }

    public void insertAfter(ItemStack existing, ItemStack stack) {
        insertRelative(existing, stack, true);
    }

    /** Shared helper for the {@code insertFirst/insertBefore/insertAfter} overloads. */
    public void insertRelative(ItemStack existing, ItemStack stack, boolean after) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        int index = -1;
        if (existing != null) {
            for (int i = 0; i < contents.size(); i++) {
                if (ItemStack.isSameItemSameComponents(contents.get(i), existing)) {
                    index = i;
                    break;
                }
            }
        }
        if (index < 0) {
            contents.add(stack);
        } else {
            contents.add(after ? index + 1 : index, stack);
        }
    }

    private it.unimi.dsi.fastutil.objects.ObjectSortedSet<ItemStack> sortedView(List<ItemStack> source) {
        it.unimi.dsi.fastutil.objects.ObjectRBTreeSet<ItemStack> sorted =
                new it.unimi.dsi.fastutil.objects.ObjectRBTreeSet<>((a, b) -> {
                    int byItem = a.getItem().toString().compareTo(b.getItem().toString());
                    if (byItem != 0) {
                        return byItem;
                    }
                    int byCount = Integer.compare(a.getCount(), b.getCount());
                    return byCount != 0 ? byCount : Integer.compare(System.identityHashCode(a), System.identityHashCode(b));
                });
        sorted.addAll(source);
        return sorted;
    }
}
