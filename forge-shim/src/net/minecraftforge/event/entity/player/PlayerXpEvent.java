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
 * {@code ExperienceOrb#playerTouch} injection (see {@code ForgeXpEventCompat} /
 * {@code ForgeEvents#playerPickupXp}); the vanilla XP application itself is not vetoed when a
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
