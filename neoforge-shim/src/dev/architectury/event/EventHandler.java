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
package dev.architectury.event;

import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;

/**
 * Architectury event handler bootstrap ({@code dev.architectury.event.EventHandler}, 13.0.8 shape).
 *
 * <p>{@link #init()} is idempotent: the first call subscribes the common-event bridge on the shared
 * Forge-family game bus ({@code MinecraftForge.EVENT_BUS}), later calls are no-ops. The bridge
 * mirrors the common slice of real Architectury's {@code EventHandlerImplCommon}
 * (mapping verified from {@code architectury-13.0.8-neoforge.jar} bytecode):</p>
 *
 * <ul>
 *   <li>{@code ServerAboutToStartEvent} → {@link LifecycleEvent#SERVER_BEFORE_START}</li>
 *   <li>{@code ServerStartingEvent} → {@link LifecycleEvent#SERVER_STARTING}</li>
 *   <li>{@code ServerStartedEvent} → {@link LifecycleEvent#SERVER_STARTED}</li>
 *   <li>{@code ServerStoppingEvent} → {@link LifecycleEvent#SERVER_STOPPING}</li>
 *   <li>{@code ServerStoppedEvent} → {@link LifecycleEvent#SERVER_STOPPED}</li>
 *   <li>{@code ServerTickEvent.Pre/Post} → {@link TickEvent#SERVER_PRE}/{@link TickEvent#SERVER_POST}</li>
 *   <li>{@code LevelTickEvent.Pre/Post} (only {@link ServerLevel} levels) →
 *       {@link TickEvent#SERVER_LEVEL_PRE}/{@link TickEvent#SERVER_LEVEL_POST}</li>
 *   <li>{@code PlayerTickEvent.Pre/Post} → {@link TickEvent#PLAYER_PRE}/{@link TickEvent#PLAYER_POST}</li>
 *   <li>{@code PlayerLoggedInEvent} ({@link ServerPlayer}) → {@link PlayerEvent#PLAYER_JOIN}</li>
 *   <li>{@code PlayerLoggedOutEvent} ({@link ServerPlayer}) → {@link PlayerEvent#PLAYER_QUIT}</li>
 * </ul>
 *
 * <p><b>诚实限制</b>：客户端专用事件（{@code ClientLifecycleEvent}、{@code ClientTickEvent}、
 * {@code ClientPlayerEvent}、GUI/渲染事件）以及命令、聊天、方块/实体交互、爆炸、战利品等其余 common
 * 事件尚未声明/桥接；{@code LifecycleEvent.SERVER_LEVEL_LOAD/UNLOAD/SAVE} 与 {@code SETUP} 未自动发布；
 * {@code EventFactory.attachToForge*} 仍是形状桩。上述均记录在 FORGE_COMPAT §7.8 残余清单。</p>
 */
public final class EventHandler {

    private static boolean initialized;

    private EventHandler() {
    }

    /** Whether {@link #init()} has already subscribed the bridge (diagnostics/self-test). */
    public static boolean isInitialized() {
        return initialized;
    }

    /** Subscribe the Forge-family bus bridge once. Safe to call from every mod's initializer. */
    public static synchronized void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        try {
            registerCommon();
        } catch (Throwable failure) {
            // Reset so a later attempt (e.g. after a class-loading fix) can retry the subscription.
            initialized = false;
            System.out.println("[Puzzle] architectury EventHandler.init bridge failed: " + failure);
        }
    }

    private static void registerCommon() {
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ServerAboutToStartEvent.class,
                event -> LifecycleEvent.SERVER_BEFORE_START.invoker().stateChanged(event.getServer()));
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ServerStartingEvent.class,
                event -> LifecycleEvent.SERVER_STARTING.invoker().stateChanged(event.getServer()));
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ServerStartedEvent.class,
                event -> LifecycleEvent.SERVER_STARTED.invoker().stateChanged(event.getServer()));
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ServerStoppingEvent.class,
                event -> LifecycleEvent.SERVER_STOPPING.invoker().stateChanged(event.getServer()));
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ServerStoppedEvent.class,
                event -> LifecycleEvent.SERVER_STOPPED.invoker().stateChanged(event.getServer()));

        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ServerTickEvent.Pre.class,
                event -> TickEvent.SERVER_PRE.invoker().tick(event.getServer()));
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ServerTickEvent.Post.class,
                event -> TickEvent.SERVER_POST.invoker().tick(event.getServer()));

        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, LevelTickEvent.Pre.class, event -> {
            if (event.level instanceof ServerLevel serverLevel) {
                TickEvent.SERVER_LEVEL_PRE.invoker().tick(serverLevel);
            }
        });
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, LevelTickEvent.Post.class, event -> {
            if (event.level instanceof ServerLevel serverLevel) {
                TickEvent.SERVER_LEVEL_POST.invoker().tick(serverLevel);
            }
        });

        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, PlayerTickEvent.Pre.class,
                event -> TickEvent.PLAYER_PRE.invoker().tick(event.player));
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, PlayerTickEvent.Post.class,
                event -> TickEvent.PLAYER_POST.invoker().tick(event.player));

        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, PlayerLoggedInEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer serverPlayer) {
                PlayerEvent.PLAYER_JOIN.invoker().join(serverPlayer);
            }
        });
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, PlayerLoggedOutEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer serverPlayer) {
                PlayerEvent.PLAYER_QUIT.invoker().quit(serverPlayer);
            }
        });
    }
}
