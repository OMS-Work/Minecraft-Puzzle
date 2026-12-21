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

/** Architectury event handler bootstrap (dev.architectury.event.EventHandler, 13.0.8 shape). */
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
