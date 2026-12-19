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

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.fml.LogicalSide;
import net.neoforged.neoforge.common.util.TriState;

/** Interaction events. Vanilla 1.21.1 never fires these; the Puzzle bridge posts them before item and block interaction so mods can alter or cancel the action. */
public class PlayerInteractEvent extends PlayerEvent implements ICancellableEvent {

    private final InteractionHand hand;
    private final ItemStack stack;
    protected final BlockPos pos;
    private boolean canceled;
    private TriState useBlock = TriState.DEFAULT;
    private TriState useItem = TriState.DEFAULT;
    private InteractionResult cancellationResult = InteractionResult.PASS;

    protected PlayerInteractEvent(Player player, InteractionHand hand) {
        this(player, hand, null, BlockPos.ZERO);
    }

    protected PlayerInteractEvent(Player player, InteractionHand hand, ItemStack stack) {
        this(player, hand, stack, BlockPos.ZERO);
    }

    protected PlayerInteractEvent(Player player, InteractionHand hand, ItemStack stack, BlockPos pos) {
        super(player);
        this.hand = hand;
        this.stack = stack;
        this.pos = pos == null ? BlockPos.ZERO : pos;
    }

    public InteractionHand getHand() {
        return hand;
    }

    public ItemStack getItemStack() {
        return stack != null ? stack : getEntity().getItemInHand(hand);
    }

    public BlockPos getPos() {
        return pos;
    }

    /** Level the interaction happens in; handlers commonly call {@code event.getLevel()}. */
    public Level getLevel() {
        return getEntity() != null ? getEntity().level() : null;
    }

    public Direction getFace() {
        return null;
    }

    public LogicalSide getSide() {
        return getEntity().level().isClientSide() ? LogicalSide.CLIENT : LogicalSide.SERVER;
    }

    public TriState getUseBlock() {
        return useBlock;
    }

    public TriState getUseItem() {
        return useItem;
    }

    public void setUseBlock(TriState useBlock) {
        this.useBlock = useBlock == null ? TriState.DEFAULT : useBlock;
    }

    public void setUseItem(TriState useItem) {
        this.useItem = useItem == null ? TriState.DEFAULT : useItem;
    }

    public InteractionResult getCancellationResult() {
        return cancellationResult;
    }

    public void setCancellationResult(InteractionResult result) {
        this.cancellationResult = result == null ? InteractionResult.PASS : result;
    }

    @Override
    public boolean isCanceled() {
        return canceled;
    }

    @Override
    public void setCanceled(boolean canceled) {
        this.canceled = canceled;
    }

    /** What kind of interaction this event describes. */
    public enum Action {
        BLOCK,
        ITEM,
        ENTITY;

        public boolean isBlock() {
            return this == BLOCK;
        }

        public boolean isItem() {
            return this == ITEM;
        }

        public boolean isEntity() {
            return this == ENTITY;
        }
    }

    public static class LeftClickEmpty extends PlayerInteractEvent {
        public LeftClickEmpty(Player player, InteractionHand hand) {
            super(player, hand);
        }

        public Action getAction() {
            return Action.ITEM;
        }
    }

    public static class RightClickEmpty extends PlayerInteractEvent {
        public RightClickEmpty(Player player, InteractionHand hand) {
            super(player, hand);
        }

        public Action getAction() {
            return Action.ITEM;
        }
    }

    public static class EntityInteract extends PlayerInteractEvent {
        private final Entity target;

        public EntityInteract(Player player, InteractionHand hand, Entity target) {
            super(player, hand);
            this.target = target;
        }

        public Entity getTarget() {
            return target;
        }

        public Action getAction() {
            return Action.ENTITY;
        }
    }

    public static class EntityInteractSpecific extends EntityInteract {
        private final Vec3 localPos;

        public EntityInteractSpecific(Player player, InteractionHand hand, Entity target, Vec3 localPos) {
            super(player, hand, target);
            this.localPos = localPos == null ? Vec3.ZERO : localPos;
        }

        public Vec3 getLocalPos() {
            return localPos;
        }
    }

    public static class RightClickBlock extends PlayerInteractEvent {
        private final BlockHitResult hitVec;
        private final Direction face;

        public RightClickBlock(Player player, InteractionHand hand, BlockPos pos, BlockHitResult hitVec) {
            super(player, hand, player == null ? null : player.getItemInHand(hand), pos);
            this.hitVec = hitVec == null
                    ? new BlockHitResult(Vec3.atCenterOf(pos == null ? BlockPos.ZERO : pos),
                            Direction.UP, pos == null ? BlockPos.ZERO : pos, false)
                    : hitVec;
            this.face = this.hitVec.getDirection();
        }

        public RightClickBlock(Player player, InteractionHand hand, BlockHitResult hitVec) {
            this(player, hand, hitVec.getBlockPos(), hitVec);
        }

        public RightClickBlock(Player player, InteractionHand hand, BlockPos pos, Direction face, Vec3 hitVec, ItemStack stack) {
            super(player, hand, stack, pos);
            this.hitVec = new BlockHitResult(hitVec == null ? Vec3.atCenterOf(pos) : hitVec,
                    face == null ? Direction.UP : face, pos, false);
            this.face = face == null ? Direction.UP : face;
        }

        public BlockHitResult getHitVec() {
            return hitVec;
        }

        @Override
        public Direction getFace() {
            return face;
        }

        @Override
        public BlockPos getPos() {
            return pos;
        }

        public Action getAction() {
            return Action.BLOCK;
        }
    }

    public static class LeftClickBlock extends PlayerInteractEvent {
        private final Direction face;

        public LeftClickBlock(Player player, InteractionHand hand, BlockPos pos, Direction face) {
            super(player, hand, player == null ? null : player.getItemInHand(hand), pos);
            this.face = face;
        }

        public LeftClickBlock(Player player, InteractionHand hand, BlockPos pos) {
            this(player, hand, pos, null);
        }

        @Override
        public Direction getFace() {
            return face;
        }

        @Override
        public BlockPos getPos() {
            return pos;
        }

        public Action getAction() {
            return Action.BLOCK;
        }
    }

    public static class RightClickItem extends PlayerInteractEvent {
        public RightClickItem(Player player, InteractionHand hand, ItemStack stack) {
            super(player, hand, stack);
        }

        public RightClickItem(Player player, InteractionHand hand) {
            super(player, hand);
        }

        public Action getAction() {
            return Action.ITEM;
        }
    }
}
