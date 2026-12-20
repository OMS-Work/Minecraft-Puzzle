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
