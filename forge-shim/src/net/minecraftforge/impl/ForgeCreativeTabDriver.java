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
package net.minecraftforge.impl;

import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.MutableHashedLinkedMap;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.EventBus;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModList;

/**
 * Replaces the Forge patch that fires {@link BuildCreativeModeTabContentsEvent} per creative tab.
 *
 * <p>Called from the same runtime patch point as the NeoForge driver ({@code CreativeTabGuard}).
 * The event is an {@code IModBusEvent}, so it is delivered to every Forge mod's own MOD bus. Mods
 * with no listener for this event are counted up front and skipped without touching the contents
 * list.</p>
 *
 * <p>Entries are mirrored into a {@link MutableHashedLinkedMap} (insertion order preserved). After
 * the event posts, the original list is rewritten in map order: removed entries are dropped and
 * appended entries follow, while the list instance itself is kept so vanilla references stay
 * valid.</p>
 */
public final class ForgeCreativeTabDriver {

    private ForgeCreativeTabDriver() {
    }

    /**
     * Fires the creative-tab contents event for one tab.
     *
     * @param tab        the tab being built
     * @param parameters the display parameters passed to {@code buildContents} (may be null)
     * @param contents   the tab's current item list; mutated in place
     */
    public static void fire(CreativeModeTab tab, CreativeModeTab.ItemDisplayParameters parameters,
                            List<ItemStack> contents) {
        if (tab == null || contents == null) {
            return;
        }

        List<ModContainer> containers = ModList.get().getMods();
        int listeners = 0;
        for (ModContainer container : containers) {
            IEventBus bus = container.getEventBus();
            if (bus instanceof EventBus eventBus) {
                listeners += eventBus.listenerCount(BuildCreativeModeTabContentsEvent.class);
            }
        }
        // Zero listeners: leave the list exactly as we found it.
        if (listeners == 0) {
            return;
        }

        ResourceKey<CreativeModeTab> tabKey = BuiltInRegistries.CREATIVE_MODE_TAB
                .getResourceKey(tab).orElse(null);

        MutableHashedLinkedMap<ItemStack, Object> entries = new MutableHashedLinkedMap<>();
        for (ItemStack stack : contents) {
            if (stack != null && !stack.isEmpty()) {
                entries.put(stack, "PARENT_AND_SEARCH_TABS");
            }
        }

        BuildCreativeModeTabContentsEvent event =
                new BuildCreativeModeTabContentsEvent(tab, tabKey, parameters, entries);

        for (ModContainer container : containers) {
            IEventBus bus = container.getEventBus();
            if (bus == null) {
                continue;
            }
            try {
                bus.post(event);
            } catch (Throwable failure) {
                System.out.println("[Puzzle] creative tab event failed for " + container.getModId()
                        + ": " + failure);
            }
        }

        // Write back in map order, keeping the original list instance.
        contents.clear();
        for (Map.Entry<ItemStack, Object> entry : entries) {
            contents.add(entry.getKey());
        }
    }
}
