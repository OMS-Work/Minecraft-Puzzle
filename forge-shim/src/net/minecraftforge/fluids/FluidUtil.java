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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.impl.CapabilityAttachBridge;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.items.IItemHandler;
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
            // SoundActions.BUCKET_FILL playback: not modeled in this lane.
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
            return false;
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

    /** Pick up a fluid into a held container; not wired. */
    public static FluidActionResult tryPickUpFluid(ItemStack container, Player player, Level level, BlockPos pos,
            Direction side) {
        return FluidActionResult.FAILURE;
    }

    /** Place a fluid from a held container; not wired. */
    public static FluidActionResult tryPlaceFluid(Player player, Level level, InteractionHand hand, BlockPos pos,
            ItemStack container, FluidStack fluid) {
        return FluidActionResult.FAILURE;
    }

    /** Place a fluid into a handler-backed world position; not wired. */
    public static boolean tryPlaceFluid(Player player, Level level, InteractionHand hand, BlockPos pos,
            IFluidHandler handler, FluidStack fluid) {
        return false;
    }

    /** Destroy the block replaced by a fluid placement; no-op in this lane. */
    public static void destroyBlockOnFluidPlacement(Level level, BlockPos pos) {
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
