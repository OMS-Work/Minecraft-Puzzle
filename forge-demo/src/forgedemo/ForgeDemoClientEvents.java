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

import com.mojang.datafixers.util.Either;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.impl.ForgeClientEvents;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Client-side Forge event subscribers used to verify the render / screen lifecycle bridges.
 *
 * <p>Registered on the shared game bus through {@code @Mod.EventBusSubscriber}; each screen class
 * reports once, the chat overlay reports at most once per tick, and the tooltip probe runs a
 * single {@code getTooltipLines} call around the 40th client tick.</p>
 */
@Mod.EventBusSubscriber(modid = "forgedemo", value = Dist.CLIENT)
public final class ForgeDemoClientEvents {

    private static int clientTickCounter;
    private static int lastChatReportedTick = -1;
    private static boolean tooltipProbed;
    private static boolean playerTickReported;
    private static final Set<String> REPORTED_SCREENS = new HashSet<>();

    private ForgeDemoClientEvents() {
    }

    @SubscribeEvent
    public static void onGatherComponents(RenderTooltipEvent.GatherComponents event) {
        // Retain one right-side custom TooltipComponent; the bridge reads it back after the
        // Component write-back pass (see probeTooltipLines).
        event.getTooltipElements().add(Either.right(new TooltipComponent() {
            @Override
            public String toString() {
                return "forgedemo-tooltip-component";
            }
        }));
        System.out.println("[ForgeDemo] tooltip gather fired (no crash)");
    }

    @SubscribeEvent
    public static void onChatOverlay(CustomizeGuiOverlayEvent.Chat event) {
        // Same tick only once: the chat overlay is redrawn every frame, so suppress repeats.
        if (clientTickCounter != lastChatReportedTick) {
            lastChatReportedTick = clientTickCounter;
            System.out.println("[ForgeDemo] chat overlay customized");
        }
    }

    @SubscribeEvent
    public static void onScreenInitPost(ScreenEvent.Init.Post event) {
        String screenName = event.getScreen().getClass().getName();
        if (REPORTED_SCREENS.add(screenName)) {
            System.out.println("[ForgeDemo] screen init post (" + screenName + ")");
        }
    }

    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        String from = event.getScreen() == null ? "null" : event.getScreen().getClass().getName();
        String to = event.getNewScreen() == null ? "null" : event.getNewScreen().getClass().getName();
        System.out.println("[ForgeDemo] screen opening (" + from + " -> " + to + ")");
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent.Pre event) {
        if (!playerTickReported) {
            playerTickReported = true;
            System.out.println("[ForgeDemo] player tick pre fired (player=" + event.player.getName() + ")");
        }
    }

    @SubscribeEvent
    public static void onEntityPlace(BlockEvent.EntityPlaceEvent event) {
        System.out.println("[ForgeDemo] block entity place event at " + event.getPos());
    }

    @SubscribeEvent
    public static void onEntityMultiPlace(BlockEvent.EntityMultiPlaceEvent event) {
        System.out.println("[ForgeDemo] block entity multi-place event at " + event.getPos()
                + " snapshots=" + event.getReplacedBlockSnapshots().size());
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        clientTickCounter++;
        if (clientTickCounter >= 40 && !tooltipProbed) {
            tooltipProbed = true;
            probeTooltipLines();
        }
    }

    /** Actively exercises the tooltip bridge: build a stone stack and ask for its tooltip lines. */
    private static void probeTooltipLines() {
        try {
            Minecraft minecraft = Minecraft.getInstance();
            Player player = minecraft != null ? minecraft.player : null;
            ItemStack stack = new ItemStack(Items.STONE);
            List<Component> lines = stack.getTooltipLines(
                    net.minecraft.world.item.Item.TooltipContext.EMPTY, player, TooltipFlag.NORMAL);
            List<TooltipComponent> right = ForgeClientEvents.retainedRightComponents();
            System.out.println("[ForgeDemo] tooltip probe lines=" + lines.size()
                    + " right-side retained=" + right.size());
        } catch (Throwable failure) {
            System.out.println("[ForgeDemo] tooltip probe failed: " + failure);
        }
    }
}
