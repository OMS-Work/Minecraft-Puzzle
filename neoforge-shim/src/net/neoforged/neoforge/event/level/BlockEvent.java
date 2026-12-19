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
package net.neoforged.neoforge.event.level;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.Event;

/** Block events. */
public class BlockEvent extends Event {

    private final LevelAccessor level;
    private final BlockPos pos;
    private final BlockState state;

    public BlockEvent(LevelAccessor level, BlockPos pos, BlockState state) {
        this.level = level;
        this.pos = pos;
        this.state = state;
    }

    public LevelAccessor getLevel() {
        return level;
    }

    public BlockPos getPos() {
        return pos;
    }

    public BlockState getState() {
        return state;
    }

    public static class EntityPlaceEvent extends BlockEvent {
        private final Entity entity;

        public EntityPlaceEvent(Level level, BlockPos pos, BlockState state, Entity entity) {
            super(level, pos, state);
            this.entity = entity;
        }

        public Entity getEntity() {
            return entity;
        }
    }

    public static class EntityMultiPlaceEvent extends EntityPlaceEvent {
        public EntityMultiPlaceEvent(Level level, BlockPos pos, BlockState state,
                                     java.util.List<?> placedAgainst, Entity entity) {
            super(level, pos, state, entity);
        }
    }

    public static class FluidPlaceBlockEvent extends BlockEvent {
        private final BlockState newState;

        public FluidPlaceBlockEvent(Level level, BlockPos pos, BlockState state, BlockState newState) {
            super(level, pos, state);
            this.newState = newState;
        }

        public BlockState getNewState() {
            return newState;
        }
    }

    public static class BreakEvent extends BlockEvent implements net.neoforged.bus.api.ICancellableEvent {
        private final net.minecraft.world.entity.player.Player player;
        private int expToDrop;

        public BreakEvent(Level level, BlockPos pos, BlockState state, net.minecraft.world.entity.player.Player player) {
            super(level, pos, state);
            this.player = player;
        }

        public net.minecraft.world.entity.player.Player getPlayer() {
            return player;
        }

        public int getExpToDrop() {
            return expToDrop;
        }

        public void setExpToDrop(int exp) {
            this.expToDrop = exp;
        }
    }

    /** Fired when a block update notifies its neighbours; cancelling suppresses the update. */
    public static class NeighborNotifyEvent extends BlockEvent implements net.neoforged.bus.api.ICancellableEvent {
        public NeighborNotifyEvent(LevelAccessor level, BlockPos pos, BlockState state) {
            super(level, pos, state);
        }
    }

    /** Fired when an entity would trample farmland; cancelling keeps the farmland. */
    public static class FarmlandTrampleEvent extends BlockEvent implements net.neoforged.bus.api.ICancellableEvent {
        private final Entity entity;
        private final float fallDistance;
        private boolean canceled;

        public FarmlandTrampleEvent(Level level, BlockPos pos, BlockState state, double fallDistance, Entity entity) {
            super(level, pos, state);
            this.fallDistance = (float) fallDistance;
            this.entity = entity;
        }

        public Entity getEntity() {
            return entity;
        }

        public float getFallDistance() {
            return fallDistance;
        }

        @Override
        public boolean isCanceled() {
            return canceled;
        }

        @Override
        public void setCanceled(boolean canceled) {
            this.canceled = canceled;
        }
    }

    public static class BlockToolModificationEvent extends BlockEvent {
        private final net.neoforged.neoforge.common.ItemAbility itemAbility;
        private final net.minecraft.world.item.context.UseOnContext context;
        private final BlockState originalState;
        private BlockState finalState;

        public BlockToolModificationEvent(BlockState state, net.minecraft.world.item.context.UseOnContext context,
                                          net.neoforged.neoforge.common.ItemAbility itemAbility, BlockState originalState) {
            super(context.getLevel(), context.getClickedPos(), state);
            this.context = context;
            this.itemAbility = itemAbility;
            this.originalState = originalState;
            this.finalState = state;
        }

        public net.neoforged.neoforge.common.ItemAbility getItemAbility() {
            return itemAbility;
        }

        public net.minecraft.world.item.context.UseOnContext getContext() {
            return context;
        }

        public net.minecraft.world.item.ItemStack getHeldItemStack() {
            return context.getItemInHand();
        }

        public BlockState getOriginalState() {
            return originalState;
        }

        public BlockState getFinalState() {
            return finalState;
        }

        public void setFinalState(BlockState state) {
            this.finalState = state;
        }
    }
}
