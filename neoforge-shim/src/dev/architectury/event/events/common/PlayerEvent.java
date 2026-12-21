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
package dev.architectury.event.events.common;

import dev.architectury.event.Event;
import dev.architectury.event.EventFactory;
import net.minecraft.server.level.ServerPlayer;

/**
 * Architectury API 13.0.8 {@code dev.architectury.event.events.common.PlayerEvent}: the
 * join/quit slice of the player event surface.
 *
 * <p>Bridged by {@code dev.architectury.event.EventHandler.init()}: {@code PLAYER_JOIN} ← Forge
 * {@code PlayerLoggedInEvent} (when the entity is a {@link ServerPlayer}), {@code PLAYER_QUIT} ←
 * Forge {@code PlayerLoggedOutEvent} (likewise).</p>
 *
 * <p><b>诚实限制</b>：13.0.8 的其余玩家事件字段（{@code PLAYER_RESPAWN}、{@code PLAYER_ADVANCEMENT}、
 * {@code PLAYER_CLONE}、{@code CRAFT_ITEM}、{@code SMELT_ITEM}、{@code PICKUP_ITEM_PRE/POST}、
 * {@code CHANGE_DIMENSION}、{@code DROP_ITEM}、{@code OPEN_MENU}、{@code CLOSE_MENU}、
 * {@code FILL_BUCKET}、{@code ATTACK_ENTITY}）在本 lane 尚未声明，引用它们的 mod 仍会
 * {@code NoSuchFieldError}；待后续切片按 13.0.8 javap 形状补齐。</p>
 */
public interface PlayerEvent {

    Event<PlayerJoin> PLAYER_JOIN = EventFactory.createLoop();

    Event<PlayerQuit> PLAYER_QUIT = EventFactory.createLoop();

    interface PlayerJoin {
        void join(ServerPlayer player);
    }

    interface PlayerQuit {
        void quit(ServerPlayer player);
    }
}
