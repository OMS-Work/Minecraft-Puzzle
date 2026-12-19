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
package net.neoforged.neoforge.event.entity.player;

import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.Event;

/** Player lifecycle events. */
public class PlayerEvent extends Event {

    private final Player player;

    public PlayerEvent(Player player) {
        this.player = player;
    }

    public Player getEntity() {
        return player;
    }

    public static class PlayerLoggedOutEvent extends PlayerEvent {
        public PlayerLoggedOutEvent(Player player) {
            super(player);
        }
    }

    /** Fired after player data is read from the save file. */
    public static class LoadFromFile extends PlayerEvent {
        public LoadFromFile(Player player) {
            super(player);
        }
    }

    /** Fired before player data is written to the save file. */
    public static class SaveToFile extends PlayerEvent {
        public SaveToFile(Player player) {
            super(player);
        }
    }

    public static class PlayerLoggedInEvent extends PlayerEvent {
        public PlayerLoggedInEvent(Player player) {
            super(player);
        }
    }

    public static class PlayerChangedDimensionEvent extends PlayerEvent {
        public PlayerChangedDimensionEvent(Player player) {
            super(player);
        }
    }

    public static class PlayerRespawnEvent extends PlayerEvent {
        public PlayerRespawnEvent(Player player) {
            super(player);
        }
    }

    public static class Clone extends PlayerEvent {
        private final Player original;
        private final boolean wasDeath;

        public Clone(Player player, Player original, boolean wasDeath) {
            super(player);
            this.original = original;
            this.wasDeath = wasDeath;
        }

        public Player getOriginal() {
            return original;
        }

        public boolean isWasDeath() {
            return wasDeath;
        }
    }

    public static class HarvestCheck extends PlayerEvent {
        private final net.minecraft.world.level.block.state.BlockState state;
        private boolean canHarvest;

        public HarvestCheck(Player player, net.minecraft.world.level.block.state.BlockState state,
                            boolean canHarvest) {
            super(player);
            this.state = state;
            this.canHarvest = canHarvest;
        }

        public net.minecraft.world.level.block.state.BlockState getTargetBlock() {
            return state;
        }

        public boolean canHarvest() {
            return canHarvest;
        }

        public void setCanHarvest(boolean canHarvest) {
            this.canHarvest = canHarvest;
        }
    }

    public static class BreakSpeed extends PlayerEvent implements net.neoforged.bus.api.ICancellableEvent {
        private final net.minecraft.world.level.block.state.BlockState state;
        private final float originalSpeed;
        private float newSpeed;
        private final java.util.Optional<net.minecraft.core.BlockPos> pos;

        public BreakSpeed(Player player, net.minecraft.world.level.block.state.BlockState state,
                          float originalSpeed, net.minecraft.core.BlockPos pos) {
            super(player);
            this.state = state;
            this.originalSpeed = originalSpeed;
            this.newSpeed = originalSpeed;
            this.pos = java.util.Optional.ofNullable(pos);
        }

        public net.minecraft.world.level.block.state.BlockState getState() {
            return state;
        }

        public float getOriginalSpeed() {
            return originalSpeed;
        }

        public float getNewSpeed() {
            return newSpeed;
        }

        public void setNewSpeed(float newSpeed) {
            this.newSpeed = newSpeed;
        }

        public java.util.Optional<net.minecraft.core.BlockPos> getPosition() {
            return pos;
        }
    }

    /** Fired when a player stops tracking another entity. */
    public static class StopTracking extends PlayerEvent {
        private final net.minecraft.world.entity.Entity target;

        public StopTracking(Player player, net.minecraft.world.entity.Entity target) {
            super(player);
            this.target = target;
        }

        public net.minecraft.world.entity.Entity getTarget() {
            return target;
        }
    }

    /** Fired when a player starts tracking another entity. */
    public static class StartTracking extends PlayerEvent {
        private final net.minecraft.world.entity.Entity target;

        public StartTracking(Player player, net.minecraft.world.entity.Entity target) {
            super(player);
            this.target = target;
        }

        public net.minecraft.world.entity.Entity getTarget() {
            return target;
        }
    }

    /** Fired when a player's game mode changes. */
    /** Fired when a player crafts an item. */
    public static class ItemCraftedEvent extends PlayerEvent {
        private final net.minecraft.world.item.ItemStack crafting;
        private final net.minecraft.world.Container inventory;

        public ItemCraftedEvent(Player player, net.minecraft.world.item.ItemStack crafting,
                                net.minecraft.world.Container inventory) {
            super(player);
            this.crafting = crafting;
            this.inventory = inventory;
        }

        public net.minecraft.world.item.ItemStack getCrafting() {
            return crafting;
        }

        public net.minecraft.world.Container getInventory() {
            return inventory;
        }
    }

    public static class PlayerChangeGameModeEvent extends PlayerEvent {

        private final net.minecraft.world.level.GameType currentGameMode;
        private final net.minecraft.world.level.GameType newGameMode;

        public PlayerChangeGameModeEvent(Player player, net.minecraft.world.level.GameType currentGameMode,
                                         net.minecraft.world.level.GameType newGameMode) {
            super(player);
            this.currentGameMode = currentGameMode;
            this.newGameMode = newGameMode;
        }

        public net.minecraft.world.level.GameType getCurrentGameMode() {
            return currentGameMode;
        }

        public net.minecraft.world.level.GameType getNewGameMode() {
            return newGameMode;
        }

        public Player getPlayer() {
            return getEntity();
        }
    }
}
