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
package net.minecraftforge.fluids;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.SoundActions;
import net.minecraftforge.common.SoundAction;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.impl.CapabilityAttachBridge;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.fluids.capability.wrappers.BucketPickupHandlerWrapper;
import net.minecraftforge.fluids.capability.wrappers.BlockFluidHandler;
import net.minecraftforge.fluids.capability.wrappers.LiquidContainerBlockFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.Optional;

/** Fluid container/transfer helpers (Forge 1.21.1 FluidUtil). */
public final class FluidUtil {

    private FluidUtil() {
    }

    /** Transfer up to maxDrain from source to dest. */
    public static FluidStack tryFluidTransfer(IFluidHandler source, IFluidHandler dest, int maxDrain,
            boolean execute) {
        if (source == null || dest == null || maxDrain <= 0) {
            return FluidStack.EMPTY;
        }
        FluidStack drained = source.drain(maxDrain, IFluidHandler.FluidAction.SIMULATE);
        if (drained.isEmpty()) {
            return FluidStack.EMPTY;
        }
        int filled = dest.fill(drained, IFluidHandler.FluidAction.SIMULATE);
        if (filled <= 0) {
            return FluidStack.EMPTY;
        }
        FluidStack transferred = new FluidStack(drained, filled);
        if (execute) {
            source.drain(transferred, IFluidHandler.FluidAction.EXECUTE);
            dest.fill(transferred, IFluidHandler.FluidAction.EXECUTE);
        }
        return transferred;
    }

    /** Transfer a fluid matching resource from source to dest. */
    public static FluidStack tryFluidTransfer(IFluidHandler source, IFluidHandler dest, FluidStack resource,
            boolean execute) {
        if (source == null || dest == null || resource == null || resource.isEmpty()) {
            return FluidStack.EMPTY;
        }
        FluidStack drained = source.drain(resource, IFluidHandler.FluidAction.SIMULATE);
        if (drained.isEmpty()) {
            return FluidStack.EMPTY;
        }
        int filled = dest.fill(drained, IFluidHandler.FluidAction.SIMULATE);
        if (filled <= 0) {
            return FluidStack.EMPTY;
        }
        FluidStack transferred = new FluidStack(drained, filled);
        if (execute) {
            source.drain(transferred, IFluidHandler.FluidAction.EXECUTE);
            dest.fill(transferred, IFluidHandler.FluidAction.EXECUTE);
        }
        return transferred;
    }

    /** Resolve the fluid handler attached to an item stack, if any. */
    public static LazyOptional<IFluidHandlerItem> getFluidHandler(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return LazyOptional.empty();
        }
        return CapabilityAttachBridge.resolve(stack, ForgeCapabilities.FLUID_HANDLER_ITEM, null);
    }

    /** The fluid contained in the stack's attached fluid handler, if any. */
    public static Optional<FluidStack> getFluidContained(ItemStack stack) {
        IFluidHandlerItem handler = getFluidHandler(stack).resolve();
        if (handler == null) {
            return Optional.empty();
        }
        FluidStack contained = handler.getFluidInTank(0);
        return contained.isEmpty() ? Optional.empty() : Optional.of(contained.copy());
    }

    /** Look up the fluid handler at a world position: the block entity at pos on level is asked for its FLUID_HANDLER capability on side (null side = unsided). */
    public static LazyOptional<IFluidHandler> getFluidHandler(Level level, BlockPos pos, Direction side) {
        return CapabilityAttachBridge.resolveAt(level, pos, ForgeCapabilities.FLUID_HANDLER, side);
    }

    /** Fill a held container from the given fluid source handler. */
    public static FluidActionResult tryFillContainer(ItemStack container, IFluidHandler fluidSource, int maxAmount,
            Player player, boolean doFill) {
        if (container == null || container.isEmpty() || fluidSource == null || maxAmount <= 0) {
            return FluidActionResult.FAILURE;
        }
        // The capability lives on the passed stack (the shim attachment service is owner-keyed;
        // a copied stack does not mirror the provider). The handler's internal tank is what the
        // transfer mutates; the returned container is the stack itself.
        LazyOptional<IFluidHandlerItem> capability = getFluidHandler(container);
        if (!capability.isPresent()) {
            return FluidActionResult.FAILURE;
        }
        IFluidHandlerItem itemHandler = capability.resolve();
        // Our shim transfer order is (source, dest): source = drained handler, dest = container.
        FluidStack transferred = tryFluidTransfer(fluidSource, itemHandler, maxAmount, false);
        if (transferred.isEmpty()) {
            return FluidActionResult.FAILURE;
        }
        if (doFill) {
            tryFluidTransfer(fluidSource, itemHandler, maxAmount, true);
            playBucketSound(player, transferred, SoundActions.BUCKET_FILL);
        }
        // The reference fills the copy's handler during simulation so getContainer() recomputes
        // the held stack; our shim has no per-stack capability copy, so the held stack is returned
        // as-is and the source/dest tanks are untouched on simulation.
        return new FluidActionResult(itemHandler.getContainer());
    }

    /** Empty a held container into the given fluid destination handler. */
    public static FluidActionResult tryEmptyContainer(ItemStack container, IFluidHandler fluidDestination, int maxAmount,
            Player player, boolean doEmpty) {
        if (container == null || container.isEmpty() || fluidDestination == null || maxAmount <= 0) {
            return FluidActionResult.FAILURE;
        }
        // The capability lives on the passed stack (the shim attachment service is owner-keyed;
        // a copied stack does not mirror the provider). The handler's internal tank is what the
        // transfer mutates; the returned container is the stack itself.
        LazyOptional<IFluidHandlerItem> capability = getFluidHandler(container);
        if (!capability.isPresent()) {
            return FluidActionResult.FAILURE;
        }
        IFluidHandlerItem itemHandler = capability.resolve();
        // Our shim transfer order is (source, dest): source = container, dest = filled handler.
        FluidStack transferred = tryFluidTransfer(itemHandler, fluidDestination, maxAmount, doEmpty);
        if (transferred.isEmpty()) {
            return FluidActionResult.FAILURE;
        }
        if (doEmpty) {
            playBucketSound(player, transferred, SoundActions.BUCKET_EMPTY);
        }
        // The reference drains the copy's handler during simulation so getContainer() recomputes
        // the held stack; our shim has no per-stack capability copy, so the held stack is returned
        // as-is and the source/dest tanks are untouched on simulation.
        return new FluidActionResult(itemHandler.getContainer());
    }

    /** Fill a held container from a source handler and stow the resulting stack into an inventory. */
    public static FluidActionResult tryFillContainerAndStow(ItemStack container, IFluidHandler fluidSource,
            IItemHandler inventory, int maxAmount, Player player, boolean doFill) {
        if (container == null || container.isEmpty()) {
            return FluidActionResult.FAILURE;
        }
        FluidActionResult result = tryFillContainer(container, fluidSource, maxAmount, player, doFill);
        if (!result.isSuccess()) {
            return FluidActionResult.FAILURE;
        }
        ItemStack stowed = result.getResult();
        if (inventory != null && !stowed.isEmpty()) {
            ItemStack remainder = ItemHandlerHelper.insertItemStacked(inventory, stowed, false);
            // Fully stowed: keep the produced container stack as the result; only an unaccepted
            // remainder is handed back. The reference splits stacks and overflows to the player.
            if (!remainder.isEmpty()) {
                stowed = remainder;
            }
        }
        return new FluidActionResult(stowed);
    }

    /** Empty a held container into a destination handler and stow the resulting stack into an inventory. */
    public static FluidActionResult tryEmptyContainerAndStow(ItemStack container, IFluidHandler fluidDestination,
            IItemHandler inventory, int maxAmount, Player player, boolean doEmpty) {
        if (container == null || container.isEmpty()) {
            return FluidActionResult.FAILURE;
        }
        FluidActionResult result = tryEmptyContainer(container, fluidDestination, maxAmount, player, doEmpty);
        if (!result.isSuccess()) {
            return FluidActionResult.FAILURE;
        }
        ItemStack stowed = result.getResult();
        if (inventory != null && !stowed.isEmpty()) {
            ItemStack remainder = ItemHandlerHelper.insertItemStacked(inventory, stowed, false);
            // Fully stowed: keep the produced container stack as the result; only an unaccepted
            // remainder is handed back. The reference splits stacks and overflows to the player.
            if (!remainder.isEmpty()) {
                stowed = remainder;
            }
        }
        return new FluidActionResult(stowed);
    }

    /** Player-held fluid interaction at (level, pos, side): resolves the world handler via #getFluidHandler and delegates to it. */
    public static boolean interactWithFluidHandler(Player player, InteractionHand hand, Level level,
            BlockPos pos, Direction side) {
        IFluidHandler handler = getFluidHandler(level, pos, side).resolve();
        if (handler == null) {
            return false;
        }
        return interactWithFluidHandler(player, hand, handler);
    }

    /** Player-held fluid interaction against a bare handler. */
    public static boolean interactWithFluidHandler(Player player, InteractionHand hand, IFluidHandler handler) {
        if (player == null || hand == null || handler == null) {
            return false;
        }
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty()) {
            return interactThroughInventory(player, handler);
        }
        FluidActionResult result = tryFillContainer(held, handler, Integer.MAX_VALUE, player, true);
        if (!result.isSuccess()) {
            result = tryEmptyContainer(held, handler, Integer.MAX_VALUE, player, true);
        }
        if (!result.isSuccess()) {
            return false;
        }
        player.setItemInHand(hand, result.getResult());
        return true;
    }

    /**
     * Fallback inventory lookup for an empty hand: scan the player's attached {@code ITEM_HANDLER}
     * for a fluid-container stack and run the fill/empty interaction against it.
     */
    private static boolean interactThroughInventory(Player player, IFluidHandler handler) {
        IItemHandler inventory = CapabilityAttachBridge.resolve(player, ForgeCapabilities.ITEM_HANDLER, null)
                .resolve();
        if (inventory == null) {
            return false;
        }
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack candidate = inventory.getStackInSlot(slot);
            if (candidate.isEmpty() || !getFluidHandler(candidate).isPresent()) {
                continue;
            }
            FluidActionResult result = tryFillContainer(candidate, handler, Integer.MAX_VALUE, player, true);
            if (!result.isSuccess()) {
                result = tryEmptyContainer(candidate, handler, Integer.MAX_VALUE, player, true);
            }
            if (result.isSuccess()) {
                if (inventory instanceof IItemHandlerModifiable modifiable) {
                    modifiable.setStackInSlot(slot, result.getResult());
                }
                return true;
            }
        }
        return false;
    }

    /**
     * Pick up the fluid at {@code pos} into a held container. The world block is wrapped as a
     * {@link BucketPickup} handler when it implements that interface; otherwise the attached
     * {@code FLUID_HANDLER} capability at the position is used. The container is filled through
     * {@link #tryFillContainer}.
     */
    public static FluidActionResult tryPickUpFluid(ItemStack container, Player player, Level level, BlockPos pos,
            Direction side) {
        if (container == null || container.isEmpty() || player == null || level == null) {
            return FluidActionResult.FAILURE;
        }
        BlockState state = level.getBlockState(pos);
        IFluidHandler handler;
        if (state.getBlock() instanceof BucketPickup pickup) {
            handler = new BucketPickupHandlerWrapper(player, pickup, level, pos);
        } else {
            LazyOptional<IFluidHandler> resolved = getFluidHandler(level, pos, side);
            if (!resolved.isPresent()) {
                return FluidActionResult.FAILURE;
            }
            handler = resolved.resolve();
        }
        return tryFillContainer(container, handler, Integer.MAX_VALUE, player, true);
    }

    /** Place a fluid from a held container into the world at {@code pos}. */
    public static FluidActionResult tryPlaceFluid(Player player, Level level, InteractionHand hand, BlockPos pos,
            ItemStack container, FluidStack fluid) {
        if (container == null || container.isEmpty() || fluid == null || fluid.isEmpty()) {
            return FluidActionResult.FAILURE;
        }
        IFluidHandlerItem handler = getFluidHandler(container).resolve();
        if (handler == null) {
            return FluidActionResult.FAILURE;
        }
        boolean placed = tryPlaceFluid(player, level, hand, pos, handler, fluid);
        if (!placed) {
            return FluidActionResult.FAILURE;
        }
        return new FluidActionResult(handler.getContainer());
    }

    /**
     * Place {@code fluid} from {@code handler} into the world at {@code pos}. Mirrors the reference
     * guard sequence: placement type check, simulated drain, replaceability / liquid-container
     * check, vaporization path, then a world-facing block transfer, with the bucket-empty sound on
     * success.
     */
    public static boolean tryPlaceFluid(Player player, Level level, InteractionHand hand, BlockPos pos,
            IFluidHandler handler, FluidStack fluid) {
        if (level == null || hand == null || handler == null || fluid == null || fluid.isEmpty()) {
            return false;
        }
        Fluid fluidType = fluid.getFluid();
        FluidType type = FluidType.forStack(fluid);
        if (fluidType == Fluids.EMPTY || !type.canBePlacedInLevel(level, pos, fluid)) {
            return false;
        }
        FluidStack simulated = handler.drain(fluid, IFluidHandler.FluidAction.SIMULATE);
        if (simulated.isEmpty()) {
            return false;
        }

        ItemStack held = player == null ? ItemStack.EMPTY : player.getItemInHand(hand);
        BlockPlaceContext context = new BlockPlaceContext(player, hand, held,
                new BlockHitResult(Vec3.ZERO, Direction.UP, pos, false));
        BlockState state = level.getBlockState(pos);
        boolean notSolid = !state.isSolid();
        boolean replaceable = state.canBeReplaced(context);
        boolean liquidContainer = state.getBlock() instanceof LiquidBlockContainer liquid
                && liquid.canPlaceLiquid(player, level, pos, state, fluidType);

        if (!level.isEmptyBlock(pos) && !notSolid && !replaceable && !liquidContainer) {
            return false;
        }

        if (type.isVaporizedOnPlacement(level, pos, fluid)) {
            FluidStack drained = handler.drain(fluid, IFluidHandler.FluidAction.EXECUTE);
            if (drained.isEmpty()) {
                return false;
            }
            type.onVaporize(player, level, pos, drained);
            return true;
        }

        IFluidHandler blockHandler;
        if (liquidContainer) {
            blockHandler = new LiquidContainerBlockFluidHandler((LiquidBlockContainer) state.getBlock(), level, pos);
        } else {
            blockHandler = getFluidBlockHandler(fluidType, level, pos);
        }
        FluidStack transferred = tryFluidTransfer(handler, blockHandler, fluid, true);
        if (transferred.isEmpty()) {
            return false;
        }
        playBucketSound(player, transferred, SoundActions.BUCKET_EMPTY);
        return true;
    }

    /**
     * Destroy the block that a fluid placement replaces (reference Forge: server side only; a
     * non-solid, non-liquid block is removed with no drops).
     */
    public static void destroyBlockOnFluidPlacement(Level level, BlockPos pos) {
        if (level == null || level.isClientSide) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        boolean notSolid = !state.isSolid();
        if (notSolid && !state.liquid()) {
            level.destroyBlock(pos, false);
        }
    }

    private static IFluidHandler getFluidBlockHandler(Fluid fluid, Level level, BlockPos pos) {
        FluidType type = FluidType.forStack(new FluidStack(fluid, FluidType.BUCKET_VOLUME));
        BlockState state = type.getBlockForFluidState(level, pos, fluid.defaultFluidState());
        return new BlockFluidHandler(state, level, pos);
    }

    private static void playBucketSound(Player player, FluidStack fluid, net.minecraftforge.common.SoundAction action) {
        if (player == null || fluid == null || fluid.isEmpty()) {
            return;
        }
        net.minecraft.world.level.Level level = player.level();
        if (level == null) {
            return;
        }
        net.minecraft.sounds.SoundEvent sound = FluidType.forStack(fluid).getSound(fluid, action);
        if (sound == null) {
            return;
        }
        level.playSound(null, player.getX(), player.getY() + 0.5D, player.getZ(), sound,
                net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    /** A filled bucket for the given fluid. */
    public static ItemStack getFilledBucket(FluidStack fluid) {
        if (fluid == null || fluid.isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (fluid.hasTag() && !fluid.getTag().isEmpty()) {
            return new ItemStack(Items.BUCKET);
        }
        if (fluid.getFluid() == Fluids.WATER) {
            return new ItemStack(Items.WATER_BUCKET);
        }
        if (fluid.getFluid() == Fluids.LAVA) {
            return new ItemStack(Items.LAVA_BUCKET);
        }
        return new ItemStack(Items.BUCKET);
    }
}
