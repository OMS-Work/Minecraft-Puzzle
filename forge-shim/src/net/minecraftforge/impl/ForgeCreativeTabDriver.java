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

/** Replaces the Forge patch that fires BuildCreativeModeTabContentsEvent per creative tab. */
public final class ForgeCreativeTabDriver {

    private ForgeCreativeTabDriver() {
    }

    /** Fires the creative-tab contents event for one tab. */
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
