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
package net.neoforged.neoforge.common.crafting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPredicate;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.HolderSetCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.NeoForgeMod;

import java.util.function.Supplier;
import java.util.stream.Stream;

public class DataComponentIngredient implements ICustomIngredient {
    public static final MapCodec<DataComponentIngredient> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            HolderSetCodec.create(Registries.ITEM, BuiltInRegistries.ITEM.holderByNameCodec(), false)
                    .fieldOf("items").forGetter(DataComponentIngredient::items),
            DataComponentPredicate.CODEC.fieldOf("components").forGetter(DataComponentIngredient::components),
            Codec.BOOL.optionalFieldOf("strict", false).forGetter(DataComponentIngredient::isStrict)
    ).apply(i, DataComponentIngredient::new));

    private final HolderSet<Item> items;
    private final DataComponentPredicate components;
    private final boolean strict;
    private final ItemStack[] stacks;

    public DataComponentIngredient(HolderSet<Item> items, DataComponentPredicate components, boolean strict) {
        this.items = items;
        this.components = components;
        this.strict = strict;
        this.stacks = items.stream()
                .map(holder -> new ItemStack(holder, 1, components.asPatch()))
                .toArray(ItemStack[]::new);
    }

    @Override
    public boolean test(ItemStack stack) {
        if (strict) {
            for (ItemStack expected : stacks) {
                if (ItemStack.isSameItemSameComponents(stack, expected)) {
                    return true;
                }
            }
            return false;
        }
        return items.contains(stack.getItemHolder()) && components.test(stack);
    }

    @Override
    public Stream<ItemStack> getItems() {
        return Stream.of(stacks);
    }

    @Override
    public boolean isSimple() {
        return false;
    }

    @Override
    public IngredientType<?> getType() {
        return NeoForgeMod.DATA_COMPONENT_INGREDIENT_TYPE.get();
    }

    public HolderSet<Item> items() {
        return items;
    }

    public DataComponentPredicate components() {
        return components;
    }

    public boolean isStrict() {
        return strict;
    }

    public static Ingredient of(boolean strict, ItemStack stack) {
        return of(strict, stack.getComponents(), stack.getItemHolder());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T> Ingredient of(boolean strict, DataComponentType<? super T> type, T value, ItemLike... items) {
        DataComponentMap.Builder builder = DataComponentMap.builder();
        builder.set((DataComponentType) type, value);
        return of(strict, builder.build(), items);
    }

    public static <T> Ingredient of(boolean strict, Supplier<? extends DataComponentType<? super T>> type, T value,
                                    ItemLike... items) {
        return of(strict, type.get(), value, items);
    }

    public static Ingredient of(boolean strict, DataComponentMap components, ItemLike... items) {
        return of(strict, components, HolderSet.direct(item -> item.asItem().builtInRegistryHolder(), items));
    }

    @SafeVarargs
    public static Ingredient of(boolean strict, DataComponentMap components, Holder<Item>... items) {
        return of(strict, components, HolderSet.direct(items));
    }

    public static Ingredient of(boolean strict, DataComponentMap components, HolderSet<Item> items) {
        return new DataComponentIngredient(items, DataComponentPredicate.allOf(components), strict).toVanilla();
    }

    @SafeVarargs
    public static Ingredient of(boolean strict, DataComponentPredicate components, Holder<Item>... items) {
        return of(strict, components, HolderSet.direct(items));
    }

    public static Ingredient of(boolean strict, DataComponentPredicate components, ItemLike... items) {
        return of(strict, components, HolderSet.direct(item -> item.asItem().builtInRegistryHolder(), items));
    }

    public static Ingredient of(boolean strict, DataComponentPredicate components, HolderSet<Item> items) {
        return new DataComponentIngredient(items, components, strict).toVanilla();
    }
}
