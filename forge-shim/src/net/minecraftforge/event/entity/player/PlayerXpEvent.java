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
package net.minecraftforge.event.entity.player;

import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.Cancelable;

/**
 * Forge experience events (1.21.1 shape).
 *
 * <p>Shapes verified with {@code javap} against {@code forge-universal.jar}:
 * {@code PlayerXpEvent(Player)} and its three cancelable inner classes
 * {@code PickupXp(Player, ExperienceOrb)}, {@code LevelChange(Player, int)} and
 * {@code XpChange(Player, int)}. The pickup payload is posted from the existing
 * {@code ExperienceOrb#playerTouch} injection is wired by {@code EventBridgeRules} rule
 * {@code forge-xp-pickup} into {@code ForgeEvents#playerPickupXp}; the vanilla XP application itself is not vetoed when a
 * listener cancels the event, matching the recorded limitation of other compat patches.</p>
 */
public class PlayerXpEvent extends PlayerEvent {

    public PlayerXpEvent(Player player) {
        super(player);
    }

    /** Fired when a player picks up an experience orb, before the orb's XP is applied. */
    @Cancelable
    public static class PickupXp extends PlayerXpEvent {

        private final ExperienceOrb orb;

        public PickupXp(Player player, ExperienceOrb orb) {
            super(player);
            this.orb = orb;
        }

        public ExperienceOrb getOrb() {
            return orb;
        }
    }

    /** Fired when the player's level changes; {@code levels} may be adjusted by listeners. */
    @Cancelable
    public static class LevelChange extends PlayerXpEvent {

        private int levels;

        public LevelChange(Player player, int levels) {
            super(player);
            this.levels = levels;
        }

        public int getLevels() {
            return levels;
        }

        public void setLevels(int levels) {
            this.levels = levels;
        }
    }

    /** Fired when the player's experience point count changes; {@code amount} may be adjusted. */
    @Cancelable
    public static class XpChange extends PlayerXpEvent {

        private int amount;

        public XpChange(Player player, int amount) {
            super(player);
            this.amount = amount;
        }

        public int getAmount() {
            return amount;
        }

        public void setAmount(int amount) {
            this.amount = amount;
        }
    }
}
