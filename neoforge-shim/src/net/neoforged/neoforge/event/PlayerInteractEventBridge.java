/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
