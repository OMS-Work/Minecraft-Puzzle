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
