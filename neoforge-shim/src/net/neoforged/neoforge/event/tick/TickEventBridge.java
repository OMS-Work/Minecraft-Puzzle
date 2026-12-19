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
package net.neoforged.neoforge.event.tick;

import java.lang.reflect.Field;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Static posting bridges injected into the vanilla game loop by TickEventsCompat. */
public final class TickEventBridge {

    private static final Field SERVER_LEVEL_TICK_TIME = findServerLevelTickTime();
    private static final boolean HAS_SERVER_LEVEL_TICK_TIME = SERVER_LEVEL_TICK_TIME != null;

    private TickEventBridge() {
    }

    private static Field findServerLevelTickTime() {
        try {
            Field field = ServerLevel.class.getDeclaredField("tickTime");
            field.setAccessible(true);
            return field;
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** True unless the real NeoForge bus is installed and nobody listens for this event type. */
    private static boolean needsPost(Class<?> eventType) {
        net.neoforged.bus.api.IEventBus bus = NeoForge.EVENT_BUS;
        if (bus instanceof net.neoforged.bus.api.EventBus concrete) {
            return concrete.hasListeners(eventType);
        }
        return true;
    }

    public static void preServerTick(Object server) {
        if (!needsPost(ServerTickEvent.Pre.class)) {
            return;
        }
        NeoForge.EVENT_BUS.post(new ServerTickEvent.Pre((MinecraftServer) server));
    }

    public static void postServerTick(Object server) {
        if (!needsPost(ServerTickEvent.Post.class)) {
            return;
        }
        NeoForge.EVENT_BUS.post(new ServerTickEvent.Post((MinecraftServer) server));
    }

    public static void preLevelTick(Level level) {
        if (!needsPost(LevelTickEvent.Pre.class)) {
            return;
        }
        NeoForge.EVENT_BUS.post(new LevelTickEvent.Pre(level));
    }

    public static void postLevelTick(Level level) {
        if (!needsPost(LevelTickEvent.Post.class)) {
            return;
        }
        boolean hasTime = true;
        if (HAS_SERVER_LEVEL_TICK_TIME && level instanceof ServerLevel) {
            try {
                hasTime = SERVER_LEVEL_TICK_TIME.getBoolean(level);
            } catch (Throwable ignored) {
                hasTime = true;
            }
        }
        NeoForge.EVENT_BUS.post(new LevelTickEvent.Post(level, hasTime));
    }

    public static void prePlayerTick(Player player) {
        if (!needsPost(PlayerTickEvent.Pre.class)) {
            return;
        }
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Pre(player));
    }

    public static void postPlayerTick(Player player) {
        if (!needsPost(PlayerTickEvent.Post.class)) {
            return;
        }
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
    }

    public static void preEntityTick(Entity entity) {
        if (!needsPost(EntityTickEvent.Pre.class)) {
            return;
        }
        NeoForge.EVENT_BUS.post(new EntityTickEvent.Pre(entity));
    }

    public static void postEntityTick(Entity entity) {
        if (!needsPost(EntityTickEvent.Post.class)) {
            return;
        }
        NeoForge.EVENT_BUS.post(new EntityTickEvent.Post(entity));
    }

    public static void preClientTick() {
        if (!needsPost(ClientTickEvent.Pre.class)) {
            return;
        }
        NeoForge.EVENT_BUS.post(new ClientTickEvent.Pre());
    }

    public static void postClientTick() {
        if (!needsPost(ClientTickEvent.Post.class)) {
            return;
        }
        NeoForge.EVENT_BUS.post(new ClientTickEvent.Post());
    }
}
