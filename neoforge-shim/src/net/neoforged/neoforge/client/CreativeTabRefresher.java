/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTab;

/**
 * Vanilla fills {@code CreativeModeTab.displayItems} once, during early bootstrap; mods that
 * register their tab entries afterwards are silently omitted. Clearing the cached list after mod
 * initialisation makes the creative screen rebuild every tab with the full registry.
 */
public final class CreativeTabRefresher {

    private CreativeTabRefresher() {
    }

    /** Fires the NeoForge tab-contents event so mods can append their own entries. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void fireContents(CreativeModeTab tab,
                                     CreativeModeTab.ItemDisplayParameters parameters,
                                     java.lang.reflect.Field field) {
        try {
            java.util.List contents = new java.util.ArrayList((java.util.Collection<?>) field.get(tab));
            int before = contents.size();
            net.neoforged.neoforge.event.CreativeTabContentsDriver.fire(
                    tab, parameters.enabledFeatures(), contents);
            if (contents.size() != before) {
                field.set(tab, contents);
            }
        } catch (Throwable failure) {
            if (Boolean.getBoolean("puzzle.debug.creative")) {
                System.out.println("[Puzzle] creative tab contents event failed: " + failure);
            }
        }
    }

    /**
     * Last-resort placeholder: a mod tab whose generator produced nothing (registrate-style
     * generators do this when their entries are not tracked) is filled with that namespace's own
     * items so the page is still usable. Vanilla tabs are never touched.
     */
    private static void placeholder(CreativeModeTab tab, java.lang.reflect.Field field) {
        try {
            net.minecraft.resources.ResourceLocation id =
                    net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab);
            if (id == null || "minecraft".equals(id.getNamespace())) {
                return;
            }
            String namespace = id.getNamespace();
            java.util.List<net.minecraft.world.item.ItemStack> items = new java.util.ArrayList<>();
            for (net.minecraft.world.item.Item item
                    : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
                net.minecraft.resources.ResourceLocation itemId =
                        net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item);
                if (itemId != null && namespace.equals(itemId.getNamespace())
                        && item != net.minecraft.world.item.Items.AIR
                        && !(item instanceof net.minecraft.world.item.BlockItem blockItem
                        && blockItem.getBlock() == null)) {
                    items.add(new net.minecraft.world.item.ItemStack(item));
                    if (items.size() >= 400) {
                        break;
                    }
                }
            }
            if (!items.isEmpty()) {
                field.set(tab, items);
                System.out.println("[Puzzle] creative tab placeholder (" + namespace + "): "
                        + items.size() + " item(s)");
            }
        } catch (Throwable failure) {
            if (Boolean.getBoolean("puzzle.debug.creative")) {
                System.out.println("[Puzzle] creative placeholder failed: " + failure);
            }
        }
    }

    public static void clearCachedContents() {
        net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
        if (minecraft == null || minecraft.level == null) {
            return;
        }
        int cleared = 0;
        try {
            java.lang.reflect.Field field = CreativeModeTab.class.getDeclaredField("displayItems");
            field.setAccessible(true);
            net.minecraft.world.item.CreativeModeTab.ItemDisplayParameters parameters =
                    new net.minecraft.world.item.CreativeModeTab.ItemDisplayParameters(
                            minecraft.level.enabledFeatures(), true, minecraft.level.registryAccess());
            for (CreativeModeTab tab : BuiltInRegistries.CREATIVE_MODE_TAB) {
                field.set(tab, null);
                try {
                    tab.buildContents(parameters);
                } catch (Throwable failure) {
                    if (Boolean.getBoolean("puzzle.debug.creative")) {
                        System.out.println("[Puzzle] creative tab rebuild failed ("
                                + tab.getDisplayName().getString() + "): " + failure);
                        failure.printStackTrace(System.out);
                    }
                }
                if (field.get(tab) == null) {
                    field.set(tab, new java.util.ArrayList<>());
                }
                fireContents(tab, parameters, field);
                if (((java.util.Collection<?>) field.get(tab)).isEmpty()) {
                    placeholder(tab, field);
                }
                cleared++;
                String name = tab.getDisplayName().getString();
                if (Boolean.getBoolean("puzzle.debug.creative") && name.toLowerCase().contains("changed")) {
                    int size = ((java.util.Collection<?>) field.get(tab)).size();
                    System.out.println("[Puzzle] creative tab '" + name + "' -> " + size + " item(s)");
                }
            }
            System.out.println("[Puzzle] rebuilt creative tab contents for " + cleared + " tab(s)");
        } catch (Throwable failure) {
            System.out.println("[Puzzle] could not reset creative tab contents: " + failure);
        }
    }
}
