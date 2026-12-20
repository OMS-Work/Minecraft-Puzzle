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
package net.minecraftforge.common.crafting.ingredients;

import com.mojang.serialization.MapCodec;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Forge serializer for custom {@link Ingredient} types. Puzzle fallback mirrors the
 * 1.21.1 / Forge 52.1 surface.
 */
public interface IIngredientSerializer<T extends Ingredient> {

    MapCodec<? extends T> codec();

    void write(RegistryFriendlyByteBuf buffer, T ingredient);

    T read(RegistryFriendlyByteBuf buffer);
}
