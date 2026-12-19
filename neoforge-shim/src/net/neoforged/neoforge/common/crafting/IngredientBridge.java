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

import com.mojang.datafixers.util.Either;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.util.NeoForgeExtraCodecs;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/** Implemented by Ingredient at load time. The shim itself compiles against unpatched vanilla. */
public interface IngredientBridge {
    ICustomIngredient getCustomIngredient();

    ItemStack[] getItems();

    default boolean isCustom() {
        return getCustomIngredient() != null;
    }

    default boolean isSimple() {
        return !isCustom() || getCustomIngredient().isSimple();
    }

    default boolean hasNoItems() {
        return getItems().length == 0;
    }

    static IngredientBridge access(Ingredient ingredient) {
        return (IngredientBridge) (Object) ingredient;
    }

    // Do not resolve the injected constructor or the type registry during vanilla bootstrap.
    final class Factory {
        private static final Constructor<Ingredient> CONSTRUCTOR;
        static {
            try {
                CONSTRUCTOR = Ingredient.class.getConstructor(ICustomIngredient.class);
            } catch (NoSuchMethodException e) {
                throw new ExceptionInInitializerError(e);
            }
        }
    }

    static boolean custom(Ingredient ingredient) {
        return access(ingredient).getCustomIngredient() != null;
    }

    static boolean simple(Ingredient ingredient) {
        ICustomIngredient custom = access(ingredient).getCustomIngredient();
        return custom == null || custom.isSimple();
    }

    static boolean noItems(Ingredient ingredient) {
        ItemStack[] items = access(ingredient).getItems();
        if (items.length == 0) {
            return true;
        }
        if (items.length == 1) {
            ItemStack stack = items[0];
            if (stack.getItem() == Items.BARRIER) {
                Component hover = stack.getHoverName();
                return hover.getString().startsWith("Empty Tag:");
            }
        }
        return false;
    }

    static Object[] values(Ingredient ingredient) {
        try {
            return (Object[]) ValueAccess.FIELD.get(ingredient);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot read ingredient values", e);
        }
    }

    static int hash(Ingredient ingredient) {
        ICustomIngredient custom = access(ingredient).getCustomIngredient();
        return custom != null ? custom.hashCode() : Arrays.hashCode(values(ingredient));
    }

    static Object[] valuesRaw(Ingredient ingredient) {
        if (custom(ingredient)) {
            throw new IllegalStateException("Cannot retrieve values from custom ingredient!");
        }
        return values(ingredient);
    }

    static Ingredient fromValues(Stream<?> values) {
        try {
            Ingredient ingredient = (Ingredient) ValueAccess.CONSTRUCTOR.newInstance(values);
            return ingredient.isEmpty() ? Ingredient.EMPTY : ingredient;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot construct ingredient from values", e);
        }
    }

    static Ingredient fromValue(Object value) {
        return fromValues(Stream.of(value));
    }

    static MapCodec<Ingredient> ingredientMapCodec() {
        MapCodec<Either<ICustomIngredient, Ingredient>> dispatched =
                NeoForgeExtraCodecs.<IngredientType<?>, ICustomIngredient, Ingredient>dispatchMapOrElse(
                        NeoForgeRegistries.INGREDIENT_TYPES.byNameCodec(),
                        ICustomIngredient::getType,
                        type -> (MapCodec) type.codec(),
                        MapCodec.assumeMapUnsafe(Ingredient.CODEC_NONEMPTY));
        return dispatched.xmap(
                either -> either.map(ICustomIngredient::toVanilla, ingredient -> ingredient),
                ingredient -> {
                    ICustomIngredient custom = access(ingredient).getCustomIngredient();
                    if (custom != null) {
                        return Either.left(custom);
                    }
                    Object[] values = values(ingredient);
                    if (values.length == 1) {
                        return Either.right(ingredient);
                    }
                    List<Ingredient> children = Arrays.stream(values)
                            .map(IngredientBridge::fromValue)
                            .toList();
                    return Either.left(new CompoundIngredient(children));
                }).validate(ingredient -> {
                    if (!custom(ingredient) && values(ingredient).length == 0) {
                        return DataResult.error(() -> "Cannot serialize empty ingredient using the map codec");
                    }
                    return DataResult.success(ingredient);
                });
    }

    static StreamCodec<RegistryFriendlyByteBuf, Ingredient> contentsStreamCodec() {
        return ItemStreamCodec.INSTANCE;
    }

    final class ValueAccess {
        static final Field FIELD;
        static final Constructor<Ingredient> CONSTRUCTOR;

        static {
            try {
                FIELD = Ingredient.class.getDeclaredField("values");
                FIELD.setAccessible(true);
                CONSTRUCTOR = Ingredient.class.getDeclaredConstructor(Stream.class);
                CONSTRUCTOR.setAccessible(true);
            } catch (ReflectiveOperationException e) {
                throw new ExceptionInInitializerError(e);
            }
        }
    }

    final class ItemStreamCodec implements StreamCodec<RegistryFriendlyByteBuf, Ingredient> {
        static final ItemStreamCodec INSTANCE = new ItemStreamCodec();

        private static StreamCodec<? super RegistryFriendlyByteBuf, ICustomIngredient> customCodec() {
            return DispatchHolder.CUSTOM;
        }

        @Override
        public Ingredient decode(RegistryFriendlyByteBuf buf) {
            int count = buf.readVarInt();
            if (count == -1) {
                return wrap(customCodec().decode(buf));
            }
            return Ingredient.of(Stream.generate(() -> ItemStack.STREAM_CODEC.decode(buf)).limit(count));
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, Ingredient ingredient) {
            IngredientBridge bridge = access(ingredient);
            if (bridge.isSimple()) {
                ItemStack.LIST_STREAM_CODEC.encode(buf, Arrays.asList(bridge.getItems()));
            } else {
                buf.writeVarInt(-1);
                @SuppressWarnings("unchecked")
                StreamCodec<RegistryFriendlyByteBuf, ICustomIngredient> codec =
                        (StreamCodec<RegistryFriendlyByteBuf, ICustomIngredient>) customCodec();
                codec.encode(buf, bridge.getCustomIngredient());
            }
        }

        static final class DispatchHolder {
            @SuppressWarnings("unchecked")
            static final StreamCodec<? super RegistryFriendlyByteBuf, ICustomIngredient> CUSTOM =
                    ByteBufCodecs.registry(NeoForgeRegistries.Keys.INGREDIENT_TYPES)
                            .dispatch(ICustomIngredient::getType,
                                    type -> (StreamCodec) type.streamCodec());
        }
    }

    static Ingredient wrap(ICustomIngredient custom) {
        try {
            return Factory.CONSTRUCTOR.newInstance(Objects.requireNonNull(custom));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot wrap custom ingredient", e);
        }
    }

    static ItemStack[] items(ICustomIngredient custom) {
        return custom.getItems().distinct().toArray(ItemStack[]::new);
    }

    static boolean test(ICustomIngredient custom, ItemStack stack) {
        return stack != null && custom.test(stack);
    }

    static boolean equal(Object[] left, Object[] right, IngredientBridge a, IngredientBridge b) {
        return Objects.equals(a.getCustomIngredient(), b.getCustomIngredient()) && Arrays.equals(left, right);
    }

    static Codec<Ingredient> extend(Codec<Ingredient> vanilla) {
        Codec<ICustomIngredient> typed = Codec.lazyInitialized(() -> NeoForgeRegistries.INGREDIENT_TYPES
                .byNameCodec().dispatch("type", ICustomIngredient::getType, IngredientType::codec));
        return new Codec<>() {
            @Override
            public <T> DataResult<Pair<Ingredient, T>> decode(DynamicOps<T> ops, T input) {
                if (hasType(ops, input)) {
                    return typed.decode(ops, input).map(pair -> pair.mapFirst(ICustomIngredient::toVanilla));
                }
                // A vanilla array can contain custom alternatives. Preserve ordinary arrays as-is.
                if (ops.getStream(input).result().filter(s -> s.anyMatch(v -> hasType(ops, v))).isPresent()) {
                    return Ingredient.CODEC_NONEMPTY.listOf().decode(ops, input)
                            .map(pair -> pair.mapFirst(list -> CompoundIngredient.of(list.toArray(Ingredient[]::new))));
                }
                return vanilla.decode(ops, input);
            }

            private <T> boolean hasType(DynamicOps<T> ops, T input) {
                return ops.getMap(input).result().map(map -> map.get("type") != null).orElse(false);
            }

            @Override
            public <T> DataResult<T> encode(Ingredient input, DynamicOps<T> ops, T prefix) {
                ICustomIngredient custom = access(input).getCustomIngredient();
                return custom == null ? vanilla.encode(input, ops, prefix) : typed.encode(custom, ops, prefix);
            }
        };
    }
}
