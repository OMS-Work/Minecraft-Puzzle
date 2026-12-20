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
package forgedemo.worldprobe;

import java.util.concurrent.atomic.AtomicInteger;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Forge world-scenario probes: real event listeners that print stable {@code [ForgeDemo] world-probe}
 * marker lines when the bridged events fire inside an auto-joined dedicated-server world.
 *
 * <p>Server-side and mod-bus listeners are registered explicitly from {@code ForgeDemo}; the
 * client-side game-bus subscribers are picked up by the {@link Mod.EventBusSubscriber} annotation on
 * the inner class. Render counters report the number of fires so the reference scenario can assert
 * the hook actually ran during real world rendering.</p>
 */
public final class WorldProbe {

    /** Shared render counters, read by the client subscribers below. */
    public static final AtomicInteger GUI_OVERLAY_FIRES = new AtomicInteger();
    public static final AtomicInteger LEVEL_STAGE_FIRES = new AtomicInteger();

    private WorldProbe() {
    }

    /** Server-side probes registered on the shared game bus from the mod constructor. */
    public static void registerServerProbes(IEventBus gameBus) {
        gameBus.addListener(EventPriority.NORMAL, false, PlayerEvent.PlayerLoggedInEvent.class, event ->
                System.out.println("[ForgeDemo] world-probe player-logged-in="
                        + event.getEntity().getName().getString()));
    }

    /** Mod-bus probes: creative tab contents rebuilt after the player joined the world. */
    public static void registerModBusProbes(IEventBus modBus) {
        modBus.addListener(EventPriority.NORMAL, false, BuildCreativeModeTabContentsEvent.class, event ->
                System.out.println("[ForgeDemo] world-probe creative-tab="
                        + event.getTabKey().location()));
    }

    /** Client-side game-bus subscribers (dist = CLIENT only). */
    @Mod.EventBusSubscriber(modid = "forgedemo", value = Dist.CLIENT)
    public static final class ClientSubscribers {

        private ClientSubscribers() {
        }

        @SubscribeEvent
        public static void playerTickPre(TickEvent.PlayerTickEvent.Pre event) {
            System.out.println("[ForgeDemo] world-probe player-tick-pre");
        }

        @SubscribeEvent
        public static void playerTickPost(TickEvent.PlayerTickEvent.Post event) {
            System.out.println("[ForgeDemo] world-probe player-tick-post");
        }

        @SubscribeEvent
        public static void chatOverlay(CustomizeGuiOverlayEvent.Chat event) {
            System.out.println("[ForgeDemo] world-probe chat-overlay posX=" + event.getPosX()
                    + " posY=" + event.getPosY());
        }

        @SubscribeEvent
        public static void screenOpening(ScreenEvent.Opening event) {
            String from = event.getScreen() == null ? "null" : event.getScreen().getClass().getSimpleName();
            String to = event.getNewScreen() == null ? "null" : event.getNewScreen().getClass().getSimpleName();
            System.out.println("[ForgeDemo] world-probe screen-opening=" + from + "->" + to);
        }

        @SubscribeEvent
        public static void clientLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
            System.out.println("[ForgeDemo] world-probe client-logging-in="
                    + (event.getPlayer() != null ? event.getPlayer().getName().getString() : "null"));
        }

        @SubscribeEvent
        public static void guiOverlay(RenderGuiOverlayEvent.Post event) {
            int count = GUI_OVERLAY_FIRES.incrementAndGet();
            System.out.println("[ForgeDemo] world-probe render-gui-overlay count=" + count);
        }

        @SubscribeEvent
        public static void levelStage(RenderLevelStageEvent event) {
            if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
                int count = LEVEL_STAGE_FIRES.incrementAndGet();
                System.out.println("[ForgeDemo] world-probe render-level-stage count=" + count);
            }
        }
    }
}
