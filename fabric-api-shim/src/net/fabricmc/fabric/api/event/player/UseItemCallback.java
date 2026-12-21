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
package net.fabricmc.fabric.api.event.player;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Called when a player right-clicks with an item. */
@FunctionalInterface
public interface UseItemCallback {

    Event<UseItemCallback> EVENT = EventFactory.createArrayBacked(UseItemCallback.class,
            listeners -> (player, world, hand) -> {
                for (UseItemCallback listener : listeners) {
                    InteractionResultHolder<ItemStack> result = listener.interact(player, world, hand);
                    if (result.getResult().consumesAction()) {
                        return result;
                    }
                }
                return InteractionResultHolder.pass(player.getItemInHand(hand));
            });

    InteractionResultHolder<ItemStack> interact(Player player, Level world, InteractionHand hand);
}