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
package net.darkhax.bookshelf.common.api.util;

import java.util.function.BiFunction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.MenuType;

import net.darkhax.bookshelf.common.api.registry.register.RegisterMenuScreen;

/**
 * Puzzle fallback for the Bookshelf {@code IGameplayHelper} service surface.
 */
public interface IGameplayHelper {

    RandomSource RNG = RandomSource.create();

    default ItemStack getCraftingRemainder(ItemStack stack) {
        return ItemStack.EMPTY;
    }

    default ItemStack inventoryInsert(ServerLevel level, BlockPos pos, Direction direction, ItemStack stack) {
        return stack;
    }

    default Container getContainer(ServerLevel level, BlockPos pos) {
        return null;
    }

    default ItemStack addItem(ItemStack stack, net.minecraft.core.NonNullList<ItemStack> slots, int[] left) {
        return stack;
    }

    <T extends BlockEntity> BlockEntityType.Builder<T> blockEntityBuilder(
            BiFunction<BlockPos, BlockState, T> factory, Block... blocks);

    <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void bindMenu(
            MenuType<? extends M> type, RegisterMenuScreen.ScreenFactory<M, U> factory);

    default void dropRemainders(Level level, BlockPos pos, ItemStack stack) {
    }

    CreativeModeTab.Builder tabBuilder();
}
