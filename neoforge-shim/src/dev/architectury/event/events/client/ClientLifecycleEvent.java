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
package dev.architectury.event.events.client;

import dev.architectury.event.Event;
import dev.architectury.event.EventFactory;
import dev.architectury.event.events.common.LifecycleEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;

/**
 * Architectury API 13.0.8 {@code dev.architectury.event.events.client.ClientLifecycleEvent}
 * (fields and nested listener interfaces verified against {@code architectury-13.0.8-neoforge.jar}
 * with {@code javap}).
 *
 * <p>Bridged by {@code dev.architectury.event.ClientEventHandler.init()} (client environment
 * only): {@link #CLIENT_SETUP} ← Forge mod-bus {@code FMLClientSetupEvent}.</p>
 *
 * <p>{@link #CLIENT_STARTED} ← Forge {@code ClientStartedEvent}; {@link #CLIENT_STOPPING} ← Forge
 * {@code ClientStoppingEvent}; {@link #CLIENT_LEVEL_LOAD} ← Forge {@code LevelEvent.Load} on the
 * client side. The self-test exercises these forwards with synthetic Forge events. Residual: the
 * real client JVM path that posts these lifecycle events on a booted game is not yet verified.</p>
 */
public interface ClientLifecycleEvent {

    Event<ClientState> CLIENT_STARTED = EventFactory.createLoop(ClientState.class);

    Event<ClientState> CLIENT_STOPPING = EventFactory.createLoop(ClientState.class);

    Event<ClientLevelState> CLIENT_LEVEL_LOAD = EventFactory.createLoop(ClientLevelState.class);

    Event<ClientState> CLIENT_SETUP = EventFactory.createLoop(ClientState.class);

    interface ClientState extends LifecycleEvent.InstanceState<Minecraft> {
    }

    interface ClientLevelState extends LifecycleEvent.LevelState<ClientLevel> {
    }
}