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
package forgedemo;

import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Independent MOD-bus subscriber for the Forge creative-tab contents event.
 *
 * <p>Appends the demo item to every built tab and logs one line per tab (tabs already seen are
 * skipped so the chat/log does not flood). Registered through
 * {@code @Mod.EventBusSubscriber(bus = MOD)}, the same way {@link ForgeDemo.ModBusSubscriber} is.</p>
 */
@Mod.EventBusSubscriber(modid = "forgedemo", bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ForgeDemoCreativeTabEvents {

    /** Tabs already reported on; keyed by {@code ResourceKey} when available, else the tab itself. */
    private static final Set<Object> SEEN_TABS = new LinkedHashSet<>();

    private ForgeDemoCreativeTabEvents() {
    }

    @SubscribeEvent
    public static void onBuildContents(BuildCreativeModeTabContentsEvent event) {
        event.accept(ForgeDemo.PUZZLE_FORGE_ITEM);
        Object identity = event.getTabKey() != null ? event.getTabKey() : event.getTab();
        if (!SEEN_TABS.add(identity)) {
            return;
        }
        System.out.println("[ForgeDemo] creative tab contents event (forgedemo)");
    }
}
