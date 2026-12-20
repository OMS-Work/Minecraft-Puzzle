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
package net.minecraftforge.items;

import net.minecraft.world.item.ItemStack;

/**
 * Mutable item handler (Forge 1.21.1 {@code IItemHandlerModifiable}): slots can be written
 * directly, bypassing the insert/extract simulation contract.
 */
public interface IItemHandlerModifiable extends IItemHandler {

    /** Replace the stack in {@code slot} with {@code stack}. */
    void setStackInSlot(int slot, ItemStack stack);
}
