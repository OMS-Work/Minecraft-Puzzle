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
package net.neoforged.neoforge.event;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Fires the NeoForge interaction events that vanilla bytecode never emits. */
public final class PlayerInteractEventBridge {

    private PlayerInteractEventBridge() {
    }

    public static boolean cancelUse(ItemStack stack, Player player, InteractionHand hand) {
        PlayerInteractEvent.RightClickItem event =
                new PlayerInteractEvent.RightClickItem(player, hand, stack);
        NeoForge.EVENT_BUS.post(event);
        return event.isCanceled() || event.getUseItem() == TriState.FALSE;
    }

    public static boolean cancelUseOnContext(ItemStack stack, Player player, Object context) {
        try {
            java.lang.reflect.Method hitMethod =
                    net.minecraft.world.item.context.UseOnContext.class.getDeclaredMethod("getHitResult");
            hitMethod.setAccessible(true);
            BlockHitResult hit = (BlockHitResult) hitMethod.invoke(context);
            java.lang.reflect.Method handMethod =
                    net.minecraft.world.item.context.UseOnContext.class.getDeclaredMethod("getHand");
            handMethod.setAccessible(true);
            InteractionHand hand = (InteractionHand) handMethod.invoke(context);
            return cancelUseOn(stack, player, hit, hand);
        } catch (Throwable failure) {
            return false;
        }
    }

    public static boolean cancelUseOn(ItemStack stack, Player player, BlockHitResult hit) {
        return cancelUseOn(stack, player, hit, InteractionHand.MAIN_HAND);
    }

    public static boolean cancelUseOn(ItemStack stack, Player player, BlockHitResult hit, InteractionHand hand) {
        PlayerInteractEvent.RightClickBlock event = new PlayerInteractEvent.RightClickBlock(
                player, hand == null ? InteractionHand.MAIN_HAND : hand, hit.getBlockPos(), hit);
        NeoForge.EVENT_BUS.post(event);
        return event.isCanceled() || event.getUseBlock() == TriState.FALSE;
    }
}
