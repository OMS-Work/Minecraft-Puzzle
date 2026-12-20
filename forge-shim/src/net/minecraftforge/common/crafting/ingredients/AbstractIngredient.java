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

import net.minecraft.world.item.crafting.Ingredient;

/**
 * Common base for Forge custom ingredients, mirroring the Forge {@code AbstractIngredient}
 * API surface.
 *
 * <p>Note: Puzzle's vanilla {@link Ingredient} exposes only {@code private} constructors and is
 * declared {@code final}, so a Java subclass cannot be expressed against this game jar the way the
 * real Forge {@code AbstractIngredient extends Ingredient} does. The concrete ingredient ships in
 * the mod jar and carries its own {@code Ingredient} behaviour; this base only declares the methods
 * a Forge custom ingredient is expected to expose. The dedicated-server bootstrap path resolves
 * ingredient serializers but does not decode Bookshelf's custom ingredient instances, so the missing
 * {@code Ingredient} superclass link is not exercised on this line.</p>
 */
public abstract class AbstractIngredient {

    /** Empty constructor, for the sake of dynamic ingredients. */
    protected AbstractIngredient() {
    }

    /** @return {@code true} when this ingredient needs no item-stack matching. */
    public abstract boolean isSimple();

    /** @return the serializer responsible for (de)serialising this ingredient. */
    public abstract IIngredientSerializer<? extends Ingredient> serializer();
}
