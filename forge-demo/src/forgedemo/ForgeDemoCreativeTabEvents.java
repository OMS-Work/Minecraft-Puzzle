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
