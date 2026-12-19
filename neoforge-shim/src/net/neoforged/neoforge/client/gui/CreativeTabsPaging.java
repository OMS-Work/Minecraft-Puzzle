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
package net.neoforged.neoforge.client.gui;

import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Splits the creative inventory tabs into pages of ten so custom tabs stop stacking on top of the vanilla ones. */
public final class CreativeTabsPaging {
    public static final int COLUMNS = 5;
    public static final int PER_PAGE = COLUMNS * 2;
    private static final int OFFSCREEN = -10000;
    private static final ResourceLocation INVENTORY_TAB = ResourceLocation.withDefaultNamespace("inventory");

    private static final Map<CreativeModeInventoryScreen, Integer> PAGE = new IdentityHashMap<>();
    private static Layout layout;
    private static List<CreativeModeTab> cachedTabs;

    private static Field imageWidthField;
    private static Field imageHeightField;

    private CreativeTabsPaging() {
    }

    private record Slot(int page, int row, int column, boolean pinned) {
    }

    private record Layout(Map<CreativeModeTab, Slot> slots, int pageCount) {
    }

    /** Tabs pinned to the first page, mirroring Fabric API's {@code ItemGroupsMixin}: all vanilla groups stay where the game put them, and only modded groups are paginated, ten per page. */
    private static final List<String> PINNED = List.of(
            "minecraft:building_blocks", "minecraft:colored_blocks", "minecraft:natural_blocks",
            "minecraft:functional_blocks", "minecraft:redstone_blocks", "minecraft:hotbar",
            "minecraft:search", "minecraft:tools_and_utilities", "minecraft:combat",
            "minecraft:food_and_drinks", "minecraft:ingredients", "minecraft:spawn_eggs",
            "minecraft:op_blocks", "minecraft:inventory");

    /** Page layout, ported from Fabric API's creative inventory pagination. */
    public static synchronized Layout layout() {
        List<CreativeModeTab> tabs = new ArrayList<>(CreativeModeTabs.tabs());
        Layout cached = layout;
        if (cached != null && tabs.equals(cachedTabs)) {
            return cached;
        }
        Map<CreativeModeTab, Slot> slots = new IdentityHashMap<>();
        int index = 0;
        int pages = 0;
        for (CreativeModeTab tab : tabs) {
            ResourceLocation key = keyOf(tab);
            if (key != null && PINNED.contains(key.toString())) {
                // Vanilla groups keep their own row/column and never leave the first page.
                slots.put(tab, new Slot(0, rowOf(tab), tab.column(), true));
                continue;
            }
            int page = index / PER_PAGE + 1;
            int offset = index % PER_PAGE;
            int row = offset < COLUMNS ? 0 : 1;
            int column = offset % COLUMNS;
            slots.put(tab, new Slot(page, row, column, false));
            pages = Math.max(pages, page + 1);
            index++;
        }
        pages = Math.max(pages, 1);
        layout = new Layout(Map.copyOf(slots), pages);
        cachedTabs = List.copyOf(tabs);
        if (dev.puzzle.kernel.Diag.enabled("creative")) {
            System.out.println("[Puzzle] creative tabs: " + tabs.size() + " tab(s), " + pages + " page(s)");
            for (CreativeModeTab tab : tabs) {
                Slot slot = slots.get(tab);
                System.out.println("[Puzzle]   " + idOf(tab) + " -> page " + slot.page()
                        + (slot.pinned() ? " (pinned)" : "") + ", row " + slot.row()
                        + ", column " + slot.column());
            }
        }
        return layout;
    }

    private static CreativeModeTab searchTab() {
        try {
            return CreativeModeTabs.searchTab();
        } catch (RuntimeException | LinkageError ignored) {
            return null;
        }
    }

    /** Render-side row for the paged layout (vanilla renderTabButton uses this). */
    public static CreativeModeTab.Row tabRow(CreativeModeTab tab) {
        Slot slot = layout().slots().get(tab);
        if (slot == null || slot.pinned()) {
            return tab.row();
        }
        return slot.row() == 0 ? CreativeModeTab.Row.TOP : CreativeModeTab.Row.BOTTOM;
    }

    /** Render-side column for the paged layout. */
    public static int tabColumn(CreativeModeTab tab) {
        Slot slot = layout().slots().get(tab);
        return slot == null || slot.pinned() ? tab.column() : slot.column();
    }

    private static int rowOf(CreativeModeTab tab) {
        return tab.row() == CreativeModeTab.Row.TOP ? 0 : 1;
    }

    private static ResourceLocation keyOf(CreativeModeTab tab) {
        return BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab);
    }

    public static int pageCount() {
        return layout().pageCount();
    }

    public static int currentPage(CreativeModeInventoryScreen screen) {
        if (PAGE.size() > 32) {
            // Screens are short-lived; the map only needs the ones still open.
            PAGE.clear();
        }
        Integer known = PAGE.get(screen);
        if (known == null) {
            known = pageOfSelectedTab(screen);
            PAGE.put(screen, known);
        }
        return Math.max(0, Math.min(known, pageCount() - 1));
    }

    public static void nextPage(CreativeModeInventoryScreen screen) {
        int next = Math.min(currentPage(screen) + 1, pageCount() - 1);
        PAGE.put(screen, next);
        selectFirstOnPage(screen);
    }

    public static void previousPage(CreativeModeInventoryScreen screen) {
        int previous = Math.max(currentPage(screen) - 1, 0);
        PAGE.put(screen, previous);
        selectFirstOnPage(screen);
    }

    /** Whether the tab belongs to the page currently shown (pinned tabs only on page 0). */
    public static boolean visible(CreativeModeInventoryScreen screen, CreativeModeTab tab) {
        Slot slot = layout().slots().get(tab);
        if (slot == null) {
            return true;
        }
        return slot.page() == currentPage(screen);
    }

    /** Clicking a tab that is not on the current page must not select it. */
    public static boolean clickable(CreativeModeInventoryScreen screen, CreativeModeTab tab) {
        return visible(screen, tab);
    }

    /** Page of the currently selected tab, used when the screen has never flipped a page. */
    private static int pageOfSelectedTab(CreativeModeInventoryScreen screen) {
        try {
            Field field = screen.getClass().getDeclaredField("selectedTab");
            field.setAccessible(true);
            Object selected = field.get(null);
            Slot slot = selected instanceof CreativeModeTab tab ? layout().slots().get(tab) : null;
            return slot == null ? 0 : slot.page();
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return 0;
        }
    }

    /** After flipping pages the previously selected tab usually lives on the old page: its button is invisible but its contents would still be on screen. */
    private static void selectFirstOnPage(CreativeModeInventoryScreen screen) {
        int page = currentPage(screen);
        CreativeModeTab candidate = null;
        int bestRow = Integer.MAX_VALUE;
        int bestColumn = Integer.MAX_VALUE;
        for (Map.Entry<CreativeModeTab, Slot> entry : layout().slots().entrySet()) {
            Slot slot = entry.getValue();
            if (slot.pinned() || slot.page() != page) {
                continue;
            }
            if (slot.column() < bestColumn || (slot.column() == bestColumn && slot.row() < bestRow)) {
                candidate = entry.getKey();
                bestRow = slot.row();
                bestColumn = slot.column();
            }
        }
        if (candidate == null) {
            return;
        }
        try {
            java.lang.reflect.Method select = screen.getClass().getDeclaredMethod(
                    "selectTab", CreativeModeTab.class);
            select.setAccessible(true);
            select.invoke(screen, candidate);
        } catch (ReflectiveOperationException | RuntimeException failure) {
            System.out.println("[Puzzle] could not select the first tab of page "
                    + page + ": " + failure);
        }
    }

    /** Left edge of the inventory panel, so callers can anchor widgets to it. */
    public static int panelLeft(CreativeModeInventoryScreen screen) {
        return (screen.width - imageWidth(screen)) / 2;
    }

    /** Width of the inventory panel image. */
    public static int panelWidth(CreativeModeInventoryScreen screen) {
        return imageWidth(screen);
    }

    /** Top edge of the inventory panel. */
    public static int panelTop(CreativeModeInventoryScreen screen) {
        return (screen.height - imageHeight(screen)) / 2;
    }

    private static Slot slot(CreativeModeInventoryScreen screen, CreativeModeTab tab) {
        Slot slot = layout().slots().get(tab);
        if (slot == null || (!slot.pinned() && slot.page() != currentPage(screen))) {
            return null;
        }
        return slot;
    }

    public static int tabX(CreativeModeInventoryScreen screen, CreativeModeTab tab) {
        Slot slot = slot(screen, tab);
        if (slot == null) {
            return OFFSCREEN;
        }
        if (tab.isAlignedRight()) {
            return imageWidth(screen) - 27 * (7 - slot.column()) + 1;
        }
        return 27 * slot.column();
    }

    public static int tabY(CreativeModeInventoryScreen screen, CreativeModeTab tab) {
        Slot slot = slot(screen, tab);
        if (slot == null) {
            return OFFSCREEN;
        }
        return slot.row() == 0 ? -32 : imageHeight(screen);
    }

    private static int imageWidth(CreativeModeInventoryScreen screen) {
        return read(screen, true);
    }

    private static int imageHeight(CreativeModeInventoryScreen screen) {
        return read(screen, false);
    }

    private static int read(CreativeModeInventoryScreen screen, boolean width) {
        try {
            Field field = width ? imageWidthField : imageHeightField;
            if (field == null) {
                String name = width ? "imageWidth" : "imageHeight";
                Class<?> type = screen.getClass();
                while (type != null) {
                    try {
                        field = type.getDeclaredField(name);
                        break;
                    } catch (NoSuchFieldException ignored) {
                        type = type.getSuperclass();
                    }
                }
                if (field == null) {
                    return width ? 195 : 136;
                }
                field.setAccessible(true);
                if (width) {
                    imageWidthField = field;
                } else {
                    imageHeightField = field;
                }
            }
            return field.getInt(screen);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return width ? 195 : 136;
        }
    }

    /** Tab id for logging; keeps the registry happy when the tab is not registered. */
    public static String idOf(CreativeModeTab tab) {
        ResourceLocation key = keyOf(tab);
        return key == null ? "?" : key.toString();
    }
}
