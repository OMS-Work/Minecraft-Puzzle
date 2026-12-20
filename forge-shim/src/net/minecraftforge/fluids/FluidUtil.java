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
package net.minecraftforge.fluids;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.impl.CapabilityAttachBridge;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.items.IItemHandler;

import java.util.Optional;

/**
 * Fluid container/transfer helpers (Forge 1.21.1 {@code FluidUtil}).
 *
 * <p>The core transfer path ({@link #tryFluidTransfer}) is real: it simulates a drain from the
 * source, simulates a fill into the destination, and only commits both sides when {@code execute}
 * is true. Item-stack container lookup resolves the {@code FLUID_HANDLER_ITEM} capability through
 * the attached-provider bridge.</p>
 *
 * <p><b>诚实限制</b>：玩家手持容器与方块交互、容器灌装/倒出与玩家背包收纳（{@code tryFillContainer}
 * 系列、{@code interactWithFluidHandler}、{@code tryPickUpFluid}/{@code tryPlaceFluid}）未接触发
 * 路径，返回失败/空结果；方块实体侧 {@code getFluidHandler(Level, BlockPos, Direction)} 未接
 * 世界查询；{@link #getFilledBucket} 暂返回通用桶，未按流体解析对应桶物品。</p>
 */
public final class FluidUtil {

    private FluidUtil() {
    }

    // ------------------------------------------------------------------ transfer

    /**
     * Transfer up to {@code maxDrain} from {@code source} to {@code dest}.
     *
     * @param execute when false, only the hypothetical movement is computed; nothing mutates
     * @return the fluid actually (or hypothetically) transferred; {@link FluidStack#EMPTY} when none
     */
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

    /**
     * Transfer a fluid matching {@code resource} from {@code source} to {@code dest}.
     *
     * @return the transferred fluid; {@link FluidStack#EMPTY} when nothing fits
     */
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

    // ------------------------------------------------------------ container lookup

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

    /** Look up a fluid handler at a world position; not wired to the world query lane. */
    public static LazyOptional<IFluidHandler> getFluidHandler(Level level, BlockPos pos, Direction side) {
        return LazyOptional.empty();
    }

    // ------------------------------------------------------------- container actions

    /** Fill a held container from a handler; not wired to the interaction lane. */
    public static FluidActionResult tryFillContainer(ItemStack container, IFluidHandler handler, int maxAmount,
            Player player, boolean doFill) {
        return FluidActionResult.FAILURE;
    }

    /** Empty a held container into a handler; not wired to the interaction lane. */
    public static FluidActionResult tryEmptyContainer(ItemStack container, IFluidHandler handler, int maxAmount,
            Player player, boolean doEmpty) {
        return FluidActionResult.FAILURE;
    }

    /** Fill a held container and stow the result into an item handler; not wired. */
    public static FluidActionResult tryFillContainerAndStow(ItemStack container, IFluidHandler handler,
            IItemHandler inventory, int maxAmount, Player player, boolean doFill) {
        return FluidActionResult.FAILURE;
    }

    /** Empty a held container and stow the result into an item handler; not wired. */
    public static FluidActionResult tryEmptyContainerAndStow(ItemStack container, IFluidHandler handler,
            IItemHandler inventory, int maxAmount, Player player, boolean doEmpty) {
        return FluidActionResult.FAILURE;
    }

    /** Player-held fluid interaction; not wired. */
    public static boolean interactWithFluidHandler(Player player, InteractionHand hand, Level level,
            BlockPos pos, Direction side) {
        return false;
    }

    /** Player-held fluid interaction against a bare handler; not wired. */
    public static boolean interactWithFluidHandler(Player player, InteractionHand hand, IFluidHandler handler) {
        return false;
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

    /** A filled bucket for the given fluid; generic bucket placeholder pending fluid-bucket lookup. */
    public static ItemStack getFilledBucket(FluidStack fluid) {
        if (fluid == null || fluid.isEmpty()) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(Items.BUCKET);
    }
}
