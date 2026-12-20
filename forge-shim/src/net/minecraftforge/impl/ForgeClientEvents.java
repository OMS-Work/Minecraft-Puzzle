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

/**
 * Bridges Forge client render / screen lifecycle events into the shared game event bus.
 *
 * <p>Glue code (see {@code net.fabricmc.fabric.impl.mixin.ForgeItemStackTooltipMixin},
 * {@code ForgeChatComponentMixin}, {@code ForgeScreenInitMixin}) calls the helpers below; every
 * helper must never throw — a failure inside a mod listener is reported and swallowed so the game
 * loop keeps going.</p>
 *
 * <p>When no listener is registered for a given event, the helpers return without touching the
 * vanilla list, pose or screen, so the behaviour is byte-identical to a non-modded client.</p>
 */
public final class ForgeClientEvents {

    /** Kept open across the HEAD/RETURN injects of {@code ChatComponent.render}. */
    private static final ThreadLocal<Boolean> CHAT_POSED = new ThreadLocal<>();

    /**
     * Replacement screen stashed by {@link #screenOpening(Screen, Screen)} for the
     * {@code @ModifyVariable} on {@code Minecraft#setScreen}; cleared after the argument is
     * rewritten. Holds {@code null} when the event was canceled (the open must be prevented).
     */
    private static final ThreadLocal<Screen> OPENING_REPLACEMENT = new ThreadLocal<>();

    /**
     * Right-side {@link TooltipComponent} entries retained from the latest
     * {@link RenderTooltipEvent.GatherComponents} event, for the probe/bridge to read back. The
     * vanilla {@code Component} tooltip list cannot represent a custom {@code TooltipComponent}; a
     * render-pipeline hook on {@code GuiGraphics} would be required to append the matching
     * {@code ClientTooltipComponent} to the rendered list (see docs/round8/forge-events.md).
     */
    private static final ThreadLocal<java.util.List<TooltipComponent>> RIGHT_RETAINED =
            ThreadLocal.withInitial(ArrayList::new);

    private ForgeClientEvents() {
    }

    private static void report(String what, Throwable failure) {
        System.out.println("[Puzzle] Forge client " + what + " bridge failed: " + failure);
    }

    /**
     * @return the number of listeners registered for a concrete event type; {@code -1} when the
     *         bus does not expose the count (callers should post anyway in that case).
     */
    private static int listenerCount(Class<?> eventType) {
        try {
            return ((EventBus) MinecraftForge.EVENT_BUS).listenerCount(eventType);
        } catch (Throwable ignored) {
            return -1;
        }
    }

    // ---- tooltip components (RenderTooltipEvent.GatherComponents) ----

    /**
     * Converts the vanilla {@code List<Component>} into the Forge
     * {@code List<Either<FormattedText, TooltipComponent>>} shape, posts the
     * {@link RenderTooltipEvent.GatherComponents} event, and converts the mod-adjusted elements back
     * to {@link Component}.
     *
     * <p>Round-trip rules:</p>
     * <ul>
     *   <li>{@code Either.left} elements that are already {@link Component} are written back in
     *   order;</li>
     *   <li>{@code Either.right} {@link TooltipComponent} entries are custom client-side components
     *   with no generic text representation. They cannot be losslessly converted back into a
     *   {@link Component}, so such entries are skipped on write-back;</li>
     *   <li>a {@code FormattedText} left element that is not a {@link Component} is skipped for the
     *   same reason.</li>
     * </ul>
     *
     * @param stack  the tooltip's item stack
     * @param lines  the vanilla tooltip lines returned by {@code ItemStack.getTooltipLines}
     * @return the original list reference when no listener ran; otherwise a new list with the
     *         write-back elements (empty when the event was cancelled, matching Forge semantics).
     */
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

    // ---- chat overlay (CustomizeGuiOverlayEvent.Chat) ----

    /**
     * HEAD of {@code ChatComponent.render}: posts the chat overlay event and, when a listener
     * changed the position, pushes a pose translated by the event's offset. The matching pop
     * happens in {@link #onChatRenderEnd(GuiGraphics)}.
     *
     * <p>Default anchor mirrors real Forge: {@code posX = 0}, {@code posY = chat.getHeight() - 40}.
     * The Y delta is divided by the chat scale, exactly like the vanilla offsetting the component
     * applies to its own messages.</p>
     */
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

    // ---- empty-hand / air right click (PlayerInteractEvent.RightClickEmpty) ----

    /**
     * Posts the non-cancellable {@link PlayerInteractEvent.RightClickEmpty} from the client
     * empty-hand / air-click path.
     *
     * <p>Mirroring Forge 52.x, the event fires per hand when the held stack is empty and the hit
     * target is {@code null} or a {@code MISS} result. The event cannot be cancelled: the vanilla
     * right-click body always runs. The headless / dedicated-server matrix never reaches this
     * client-only {@code Minecraft#startUseItem} path, so the trigger is not exercised offline.</p>
     */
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

    // ---- screen init (ScreenEvent.Init.Pre / Post) ----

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

    // ---- screen opening (ScreenEvent.Opening) ----

    /**
     * HEAD of {@code Minecraft.setScreen(Screen)}: posts {@link ScreenEvent.Opening}.
     *
     * @param currentScreen the screen currently open (may be {@code null})
     * @param newScreen     the screen that vanilla is about to open
     * @return {@code null} when the event was cancelled and the open should be prevented; otherwise
     *         the (possibly listener-swapped) screen to open. With no listener registered the
     *         original {@code newScreen} is returned untouched.
     *
     *         <p>The listener-swapped replacement is stashed in {@link #OPENING_REPLACEMENT} so the
     *         matching {@code @ModifyVariable} on the {@code setScreen} argument can rewrite it
     *         (a plain HEAD injector cannot change the incoming argument). The cancel path and all
     *         accessors work through this bridge.</p>
     */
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

    /**
     * {@code @ModifyVariable} companion for {@code Minecraft#setScreen}: returns the screen
     * stashed by {@link #screenOpening(Screen, Screen)} when a listener swapped it, otherwise the
     * original argument. A {@code null} stashed value means the event was canceled; the HEAD
     * inject already canceled the vanilla body, so the rewritten argument is irrelevant there.
     */
    public static Screen openingReplacement(Screen original) {
        Screen replacement = OPENING_REPLACEMENT.get();
        OPENING_REPLACEMENT.remove();
        return replacement != null ? replacement : original;
    }

    // ---- screen render (ScreenEvent.Render.Pre / Post) ----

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

    // ---- HUD render (RenderGuiOverlayEvent.Pre / Post) ----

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

    // ---- level render (RenderLevelStageEvent.AFTER_LEVEL) ----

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
