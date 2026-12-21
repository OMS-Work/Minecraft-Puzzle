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
package net.fabricmc.fabric.api.entity.event.v1;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;

/** Server player lifecycle events. */
public final class ServerPlayerEvents {

    public interface CopyFrom {
        void copyFromPlayer(ServerPlayer oldPlayer, ServerPlayer newPlayer, boolean alive);
    }

    public interface AfterRespawn {
        void afterRespawn(ServerPlayer oldPlayer, ServerPlayer newPlayer, boolean alive);
    }

    public interface Join {
        void onPlayerJoin(ServerPlayer player);
    }

    public interface Leave {
        void onPlayerLeave(ServerPlayer player);
    }

    public interface AllowDeath {
        boolean allowPlayerDeath(ServerPlayer player, DamageSource source, float amount);
    }

    public static final Event<CopyFrom> COPY_FROM = EventFactory.createArrayBacked(CopyFrom.class,
            listeners -> (oldPlayer, newPlayer, alive) -> {
                for (CopyFrom listener : listeners) {
                    listener.copyFromPlayer(oldPlayer, newPlayer, alive);
                }
            });

    public static final Event<AfterRespawn> AFTER_RESPAWN = EventFactory.createArrayBacked(AfterRespawn.class,
            listeners -> (oldPlayer, newPlayer, alive) -> {
                for (AfterRespawn listener : listeners) {
                    listener.afterRespawn(oldPlayer, newPlayer, alive);
                }
            });

    public static final Event<Join> JOIN = EventFactory.createArrayBacked(Join.class,
            listeners -> player -> {
                for (Join listener : listeners) {
                    listener.onPlayerJoin(player);
                }
            });

    public static final Event<Leave> LEAVE = EventFactory.createArrayBacked(Leave.class,
            listeners -> player -> {
                for (Leave listener : listeners) {
                    listener.onPlayerLeave(player);
                }
            });

    public static final Event<AllowDeath> ALLOW_DEATH = EventFactory.createArrayBacked(AllowDeath.class,
            listeners -> (player, source, amount) -> {
                for (AllowDeath listener : listeners) {
                    if (!listener.allowPlayerDeath(player, source, amount)) {
                        return false;
                    }
                }
                return true;
            });

    private ServerPlayerEvents() {
    }
}
