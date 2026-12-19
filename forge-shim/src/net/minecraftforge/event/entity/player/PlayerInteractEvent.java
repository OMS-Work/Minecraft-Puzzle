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

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.LogicalSide;

/**
 * Forge player interaction events (1.21.1 shape).
 *
 * <p>{@code RightClickItem} / {@code RightClickBlock} are fired from the existing item-use patch
 * ({@code PlayerInteractEventCompat}); the entity-interact and left-click variants are shapes only:
 * the vanilla {@code Entity#interactAt/interact} and attack-mining paths are not patched in this
 * lane, so they have no trigger point yet.</p>
 */
public class PlayerInteractEvent extends PlayerEvent {

    private final InteractionHand hand;
    private final BlockPos pos;
    private final Direction face;
    private InteractionResult cancellationResult = InteractionResult.PASS;

    protected PlayerInteractEvent(Player player, InteractionHand hand, BlockPos pos, Direction face) {
        super(player);
        this.hand = hand;
        this.pos = pos;
        this.face = face;
    }

    public InteractionHand getHand() {
        return hand;
    }

    public BlockPos getPos() {
        return pos;
    }

    public Direction getFace() {
        return face;
    }

    public InteractionResult getCancellationResult() {
        return cancellationResult;
    }

    public void setCancellationResult(InteractionResult result) {
        this.cancellationResult = result;
    }

    /** The itemstack in the involved hand, or {@link ItemStack#EMPTY} when the hand is empty. */
    public ItemStack getItemStack() {
        return getEntity().getItemInHand(hand);
    }

    /** Convenience accessor for the level the interaction happens in. */
    public Level getLevel() {
        return getEntity().level();
    }

    /** Effective logical side of this interaction. */
    public LogicalSide getSide() {
        return getLevel().isClientSide() ? LogicalSide.CLIENT : LogicalSide.SERVER;
    }

    /** Right-click on an entity where the clicked local vector is known. */
    @Cancelable
    public static class EntityInteractSpecific extends PlayerInteractEvent {

        private final Vec3 localPos;
        private final Entity target;

        public EntityInteractSpecific(Player player, InteractionHand hand, Entity target, Vec3 localPos) {
            super(player, hand, target.blockPosition(), null);
            this.localPos = localPos;
            this.target = target;
        }

        public Vec3 getLocalPos() {
            return localPos;
        }

        public Entity getTarget() {
            return target;
        }
    }

    /** General right-click on an entity, fired after {@link EntityInteractSpecific} passes. */
    @Cancelable
    public static class EntityInteract extends PlayerInteractEvent {

        private final Entity target;

        public EntityInteract(Player player, InteractionHand hand, Entity target) {
            super(player, hand, target.blockPosition(), null);
            this.target = target;
        }

        public Entity getTarget() {
            return target;
        }
    }

    /** Right click on a block; {@code useBlock}/{@code useItem} steer vanilla's follow-up calls. */
    @Cancelable
    public static class RightClickBlock extends PlayerInteractEvent {

        private Result useBlock = Result.DEFAULT;
        private Result useItem = Result.DEFAULT;
        private final BlockHitResult hitVec;

        public RightClickBlock(Player player, InteractionHand hand, BlockPos pos, BlockHitResult hitVec) {
            super(player, hand, pos, hitVec == null ? null : hitVec.getDirection());
            this.hitVec = hitVec;
        }

        public Result getUseBlock() {
            return useBlock;
        }

        public Result getUseItem() {
            return useItem;
        }

        public BlockHitResult getHitVec() {
            return hitVec;
        }

        public void setUseBlock(Result triggerBlock) {
            this.useBlock = triggerBlock;
        }

        public void setUseItem(Result triggerItem) {
            this.useItem = triggerItem;
        }

        @Override
        public void setCanceled(boolean canceled) {
            super.setCanceled(canceled);
            if (canceled) {
                useBlock = Result.DENY;
                useItem = Result.DENY;
            }
        }
    }

    /** Right click in the air / with no block target. */
    @Cancelable
    public static class RightClickItem extends PlayerInteractEvent {
        public RightClickItem(Player player, InteractionHand hand) {
            super(player, hand, player == null ? BlockPos.ZERO : player.blockPosition(), null);
        }
    }

    /** Right click empty space with an empty hand (client side only; cannot be cancelled). */
    public static class RightClickEmpty extends PlayerInteractEvent {
        public RightClickEmpty(Player player, InteractionHand hand) {
            super(player, hand, player == null ? BlockPos.ZERO : player.blockPosition(), null);
        }
    }

    /** Left click on a block (client or server, depending on the vanilla call site). */
    @Cancelable
    public static class LeftClickBlock extends PlayerInteractEvent {

        private Result useBlock = Result.DEFAULT;
        private Result useItem = Result.DEFAULT;
        private final Action action;

        public LeftClickBlock(Player player, BlockPos pos, Direction face, Action action) {
            super(player, InteractionHand.MAIN_HAND, pos, face);
            this.action = action;
        }

        public Result getUseBlock() {
            return useBlock;
        }

        public Result getUseItem() {
            return useItem;
        }

        public Action getAction() {
            return action;
        }

        public void setUseBlock(Result triggerBlock) {
            this.useBlock = triggerBlock;
        }

        public void setUseItem(Result triggerItem) {
            this.useItem = triggerItem;
        }

        @Override
        public void setCanceled(boolean canceled) {
            super.setCanceled(canceled);
            if (canceled) {
                useBlock = Result.DENY;
                useItem = Result.DENY;
            }
        }

        public static enum Action {
            /** The player first left clicks a block. */
            START,
            /** The player stops left clicking after the block is completely broken. */
            STOP,
            /** The player releases the button or loses target before the block breaks. */
            ABORT,
            /** Actively mining on the client side (fired every client tick). */
            CLIENT_HOLD;

            public static Action convert(ServerboundPlayerActionPacket.Action action) {
                return switch (action) {
                    case START_DESTROY_BLOCK -> START;
                    case STOP_DESTROY_BLOCK -> STOP;
                    case ABORT_DESTROY_BLOCK -> ABORT;
                    default -> START;
                };
            }
        }
    }

    /** Left click in the air (client side only; cannot be cancelled). */
    public static class LeftClickEmpty extends PlayerInteractEvent {
        public LeftClickEmpty(Player player) {
            super(player, InteractionHand.MAIN_HAND, player == null ? BlockPos.ZERO : player.blockPosition(), null);
        }
    }
}
