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
package net.minecraftforge.event.level;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

import java.util.List;

/** Forge block events (1.21.1 shape). */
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

    /**
     * Fired before a server player breaks a block. Cancelling (or setting {@code expToDrop} to a
     * negative value) prevents the break; the current bridge honours cancellation only, so
     * {@code expToDrop} write-back is a documented gap.
     */
    @Cancelable
    public static class BreakEvent extends BlockEvent {

        private final Player player;
        private int exp;

        public BreakEvent(Level level, BlockPos pos, BlockState state, Player player) {
            super(level, pos, state);
            this.player = player;
        }

        public Player getPlayer() {
            return player;
        }

        public int getExpToDrop() {
            return exp;
        }

        public void setExpToDrop(int exp) {
            this.exp = exp;
        }
    }

    /**
     * Fired when an entity (usually a player) places a block. Cancelling prevents the placement.
     *
     * <p>Shape only in this lane: no placement path is patched to post the event yet. In Forge
     * 52.x the hook is {@code ForgeHooks.onPlaceItemIntoWorld(UseOnContext)}: vanilla {@code setBlock}
     * calls are captured through the Level snapshot machinery ({@code captureBlockSnapshots} /
     * {@code capturedBlockSnapshots} / {@code BlockSnapshot.create}) around the {@code Item#useOn}
     * call, and those snapshots feed this event's {@code placedBlock} / {@code placedAgainst}.
     * Puzzle's vanilla {@code Level} has none of that capture state, so a faithful trigger needs a
     * Level-level snapshot instrument; a cancelled placement must also revert the captured
     * snapshots. The cancel/revert path cannot be reproduced with the two proven ASM envelopes
     * without fresh locals (which throw {@code NegativeArraySizeException} under COMPUTE_FRAMES), so
     * this remains a documented gap. Note 1.21.1 has no {@code BlockEvent.PlaceEvent}.</p>
     */
    @Cancelable
    public static class EntityPlaceEvent extends BlockEvent {

        private final Entity entity;
        private final BlockSnapshot blockSnapshot;
        private final BlockState placedBlock;
        private final BlockState placedAgainst;

        public EntityPlaceEvent(BlockSnapshot blockSnapshot, BlockState placedAgainst, Entity entity) {
            super(blockSnapshot.getLevel(), blockSnapshot.getPos(),
                    !(entity instanceof Player) ? blockSnapshot.getReplacedBlock()
                            : blockSnapshot.getCurrentBlock());
            this.entity = entity;
            this.blockSnapshot = blockSnapshot;
            this.placedBlock = !(entity instanceof Player) ? blockSnapshot.getReplacedBlock()
                    : blockSnapshot.getCurrentBlock();
            this.placedAgainst = placedAgainst;
        }

        public Entity getEntity() {
            return entity;
        }

        public BlockSnapshot getBlockSnapshot() {
            return blockSnapshot;
        }

        public BlockState getPlacedBlock() {
            return placedBlock;
        }

        public BlockState getPlacedAgainst() {
            return placedAgainst;
        }
    }

    /**
     * Fired when one placement replaces several blocks at once (e.g. a bed, door or double
     * plant). The state exposed is where the placed block would sit if placement were single.
     *
     * <p>Same snapshot-capture gap as {@link EntityPlaceEvent}: the multi-block snapshot list is
     * not produced on any patched path yet.</p>
     */
    @Cancelable
    public static class EntityMultiPlaceEvent extends EntityPlaceEvent {

        private final List<BlockSnapshot> blockSnapshots;

        public EntityMultiPlaceEvent(List<BlockSnapshot> blockSnapshots, BlockState placedAgainst,
                                      Entity entity) {
            super(blockSnapshots.get(0), placedAgainst, entity);
            this.blockSnapshots = List.copyOf(blockSnapshots);
        }

        /** Immutable list of snapshots for every block replaced by this placement. */
        public List<BlockSnapshot> getReplacedBlockSnapshots() {
            return blockSnapshots;
        }
    }
}
