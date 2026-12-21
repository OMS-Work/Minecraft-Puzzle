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

import com.mojang.blaze3d.platform.Window;
import com.mojang.datafixers.util.Either;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.EventBus;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/** Bridges Forge client render / screen lifecycle events into the shared game event bus. */
public final class ForgeClientEvents {

    /** Kept open across the HEAD/RETURN injects of {@code ChatComponent.render}. */
    private static final ThreadLocal<Boolean> CHAT_POSED = new ThreadLocal<>();

    /** Replacement screen stashed by #screenOpening(Screen, Screen) for the @ModifyVariable on Minecraft#setScreen; cleared after the argument is rewritten. */
    private static final ThreadLocal<Screen> OPENING_REPLACEMENT = new ThreadLocal<>();

    /** Right-side TooltipComponent entries retained from the latest RenderTooltipEvent.GatherComponents event, for the probe/bridge to read back. */
    private static final ThreadLocal<java.util.List<TooltipComponent>> RIGHT_RETAINED =
            ThreadLocal.withInitial(ArrayList::new);

    private ForgeClientEvents() {
    }

    private static void report(String what, Throwable failure) {
        System.out.println("[Puzzle] Forge client " + what + " bridge failed: " + failure);
    }

    private static int listenerCount(Class<?> eventType) {
        try {
            return ((EventBus) MinecraftForge.EVENT_BUS).listenerCount(eventType);
        } catch (Throwable ignored) {
            return -1;
        }
    }

    /** Converts the vanilla List into the Forge List > shape, posts the RenderTooltipEvent.GatherComponents event, and converts the mod-adjusted elements back to Component. */
    public static List<Component> gatherComponents(ItemStack stack, List<Component> lines,
            net.minecraft.world.item.Item.TooltipContext context, Player player, TooltipFlag flag) {
        if (stack == null || lines == null) {
            return lines;
        }
        if (listenerCount(RenderTooltipEvent.GatherComponents.class) == 0) {
            return lines;
        }

        Minecraft minecraft = Minecraft.getInstance();
        Window window = minecraft != null ? minecraft.getWindow() : null;
        int screenWidth = window != null ? window.getGuiScaledWidth() : 0;
        int screenHeight = window != null ? window.getGuiScaledHeight() : 0;
        // -1: unlimited maximum width; vanilla still wraps to the screen bounds.
        int maxWidth = -1;

        List<Either<FormattedText, TooltipComponent>> elements = new ArrayList<>(lines.size());
        for (Component line : lines) {
            elements.add(Either.left(line));
        }

        RenderTooltipEvent.GatherComponents event = new RenderTooltipEvent.GatherComponents(
                stack, screenWidth, screenHeight, elements, maxWidth);
        boolean canceled;
        try {
            canceled = MinecraftForge.EVENT_BUS.post(event);
        } catch (Throwable failure) {
            report("GatherComponents", failure);
            return lines;
        }

        // Real Forge: cancelling GatherComponents leaves the tooltip empty.
        if (canceled) {
            return new ArrayList<>();
        }

        List<Component> writeBack = new ArrayList<>(elements.size());
        RIGHT_RETAINED.get().clear();
        for (Either<FormattedText, TooltipComponent> element : elements) {
            Optional<FormattedText> left = element.left();
            if (left.isPresent() && left.get() instanceof Component component) {
                writeBack.add(component);
            }
            element.right().ifPresent(RIGHT_RETAINED.get()::add);
        }
        return writeBack;
    }

    /** Snapshot of the right-side {@link TooltipComponent} entries retained by the latest event. */
    public static List<TooltipComponent> retainedRightComponents() {
        List<TooltipComponent> out = new ArrayList<>(RIGHT_RETAINED.get());
        RIGHT_RETAINED.get().clear();
        return out;
    }

    /** HEAD of ChatComponent.render: posts the chat overlay event and, when a listener changed the position, pushes a pose translated by the event's offset. */
    public static void onChatRenderStart(ChatComponent chat, GuiGraphics graphics, float partialTick) {
        if (chat == null || graphics == null) {
            return;
        }
        if (listenerCount(CustomizeGuiOverlayEvent.Chat.class) == 0) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        Window window = minecraft != null ? minecraft.getWindow() : null;
        int posX = 0;
        int posY = chat.getHeight() - 40;

        CustomizeGuiOverlayEvent.Chat event = new CustomizeGuiOverlayEvent.Chat(
                window, graphics, partialTick, posX, posY);
        try {
            MinecraftForge.EVENT_BUS.post(event);
        } catch (Throwable failure) {
            report("CustomizeGuiOverlayEvent.Chat", failure);
            return;
        }

        double scale = chat.getScale();
        double dx = event.getPosX() - posX;
        double dy = (event.getPosY() - posY) / scale;
        graphics.pose().pushPose();
        graphics.pose().translate(dx, dy, 0.0D);
        CHAT_POSED.set(Boolean.TRUE);
    }

    /** RETURN of {@code ChatComponent.render}: pops the pose pushed by {@link #onChatRenderStart}. */
    public static void onChatRenderEnd(GuiGraphics graphics) {
        if (graphics != null && Boolean.TRUE.equals(CHAT_POSED.get())) {
            graphics.pose().popPose();
            CHAT_POSED.remove();
        }
    }

    /** Posts the non-cancellable PlayerInteractEvent.RightClickEmpty from the client empty-hand / air-click path. */
    public static void rightClickEmpty(Minecraft minecraft) {
        if (minecraft == null || minecraft.player == null) {
            return;
        }
        if (listenerCount(PlayerInteractEvent.RightClickEmpty.class) == 0) {
            return;
        }
        Player player = minecraft.player;
        HitResult hit = minecraft.hitResult;
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.isEmpty() && (hit == null || hit.getType() == HitResult.Type.MISS)) {
                try {
                    MinecraftForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickEmpty(player, hand));
                } catch (Throwable failure) {
                    report("PlayerInteractEvent.RightClickEmpty", failure);
                }
            }
        }
    }

    /** HEAD of {@code Screen.init(Minecraft, int, int)}: posts {@link ScreenEvent.Init.Pre}. */
    public static void screenInitPre(Screen screen, List<GuiEventListener> listeners,
            Consumer<GuiEventListener> add, Consumer<GuiEventListener> remove) {
        if (screen == null) {
            return;
        }
        if (listenerCount(ScreenEvent.Init.Pre.class) == 0) {
            return;
        }
        try {
            MinecraftForge.EVENT_BUS.post(new ScreenEvent.Init.Pre(screen, listeners, add, remove));
        } catch (Throwable failure) {
            report("ScreenEvent.Init.Pre", failure);
        }
    }

    /** RETURN of {@code Screen.init(Minecraft, int, int)}: posts {@link ScreenEvent.Init.Post}. */
    public static void screenInitPost(Screen screen, List<GuiEventListener> listeners,
            Consumer<GuiEventListener> add, Consumer<GuiEventListener> remove) {
        if (screen == null) {
            return;
        }
        if (listenerCount(ScreenEvent.Init.Post.class) == 0) {
            return;
        }
        try {
            MinecraftForge.EVENT_BUS.post(new ScreenEvent.Init.Post(screen, listeners, add, remove));
        } catch (Throwable failure) {
            report("ScreenEvent.Init.Post", failure);
        }
    }

    /** HEAD of Minecraft.setScreen(Screen): posts ScreenEvent.Opening. */
    public static Screen screenOpening(Screen currentScreen, Screen newScreen) {
        if (newScreen == null) {
            OPENING_REPLACEMENT.remove();
            return null;
        }
        if (listenerCount(ScreenEvent.Opening.class) == 0) {
            OPENING_REPLACEMENT.set(newScreen);
            return newScreen;
        }
        ScreenEvent.Opening event = new ScreenEvent.Opening(currentScreen, newScreen);
        boolean canceled;
        try {
            canceled = MinecraftForge.EVENT_BUS.post(event);
        } catch (Throwable failure) {
            report("ScreenEvent.Opening", failure);
            OPENING_REPLACEMENT.set(newScreen);
            return newScreen;
        }
        if (canceled) {
            OPENING_REPLACEMENT.set(null);
            return null;
        }
        Screen replacement = event.getNewScreen();
        OPENING_REPLACEMENT.set(replacement);
        return replacement;
    }

    /** @ModifyVariable companion for Minecraft#setScreen: returns the screen stashed by #screenOpening(Screen, Screen) when a listener swapped it, otherwise the original argument. */
    public static Screen openingReplacement(Screen original) {
        Screen replacement = OPENING_REPLACEMENT.get();
        OPENING_REPLACEMENT.remove();
        return replacement != null ? replacement : original;
    }

    /** HEAD of {@code Screen.render}: posts {@link ScreenEvent.Render.Pre}. */
    public static void screenRenderPre(Screen screen, GuiGraphics graphics, int mouseX, int mouseY,
                                        float partialTick) {
        if (screen == null || graphics == null) {
            return;
        }
        if (listenerCount(ScreenEvent.Render.Pre.class) == 0) {
            return;
        }
        try {
            MinecraftForge.EVENT_BUS.post(
                    new ScreenEvent.Render.Pre(screen, graphics, mouseX, mouseY, partialTick));
        } catch (Throwable failure) {
            report("ScreenEvent.Render.Pre", failure);
        }
    }

    /** RETURN of {@code Screen.render}: posts {@link ScreenEvent.Render.Post}. */
    public static void screenRenderPost(Screen screen, GuiGraphics graphics, int mouseX, int mouseY,
                                        float partialTick) {
        if (screen == null || graphics == null) {
            return;
        }
        if (listenerCount(ScreenEvent.Render.Post.class) == 0) {
            return;
        }
        try {
            MinecraftForge.EVENT_BUS.post(
                    new ScreenEvent.Render.Post(screen, graphics, mouseX, mouseY, partialTick));
        } catch (Throwable failure) {
            report("ScreenEvent.Render.Post", failure);
        }
    }

    /** HEAD of {@code Gui#render}: posts the Forge {@link RenderGuiOverlayEvent.Pre}. */
    public static void onGuiRenderPre(GuiGraphics graphics, DeltaTracker tickCounter) {
        if (graphics == null) {
            return;
        }
        if (listenerCount(RenderGuiOverlayEvent.Pre.class) == 0) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Window window = minecraft != null ? minecraft.getWindow() : null;
        float partialTick = tickCounter != null ? tickCounter.getGameTimeDeltaPartialTick(false) : 0.0F;
        try {
            MinecraftForge.EVENT_BUS.post(
                    new RenderGuiOverlayEvent.Pre(window, graphics, partialTick, null));
        } catch (Throwable failure) {
            report("RenderGuiOverlayEvent.Pre", failure);
        }
    }

    /** RETURN of {@code Gui#render}: posts the Forge {@link RenderGuiOverlayEvent.Post}. */
    public static void onGuiRenderPost(GuiGraphics graphics, DeltaTracker tickCounter) {
        if (graphics == null) {
            return;
        }
        if (listenerCount(RenderGuiOverlayEvent.Post.class) == 0) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Window window = minecraft != null ? minecraft.getWindow() : null;
        float partialTick = tickCounter != null ? tickCounter.getGameTimeDeltaPartialTick(false) : 0.0F;
        try {
            MinecraftForge.EVENT_BUS.post(
                    new RenderGuiOverlayEvent.Post(window, graphics, partialTick, null));
        } catch (Throwable failure) {
            report("RenderGuiOverlayEvent.Post", failure);
        }
    }

    /** RETURN of {@code LevelRenderer#renderLevel}: posts the AFTER_LEVEL stage on the Forge bus. */
    public static void onLevelRender(LevelRenderer renderer, Camera camera, DeltaTracker tickCounter,
                                     Matrix4f projectionMatrix, Matrix4f modelViewMatrix) {
        if (renderer == null) {
            return;
        }
        try {
            MinecraftForge.EVENT_BUS.post(new RenderLevelStageEvent(
                    RenderLevelStageEvent.Stage.AFTER_LEVEL, renderer, null,
                    modelViewMatrix, projectionMatrix, tickCounter, camera, null));
        } catch (Throwable failure) {
            report("Forge RenderLevelStageEvent", failure);
        }
    }
}
