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
package net.neoforged.neoforge.fluids.crafting;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.util.NeoForgeExtraCodecs;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Fluid ingredient base. */
public abstract class FluidIngredient implements Predicate<FluidStack> {
    private static final MapCodec<FluidIngredient> SINGLE_OR_TAG_CODEC =
            MapCodec.recursive("FluidIngredient.SINGLE_OR_TAG_CODEC", codec -> singleOrTagCodec());
    public static final MapCodec<FluidIngredient> MAP_CODEC_NONEMPTY = makeMapCodec();
    private static final Codec<FluidIngredient> MAP_CODEC_CODEC = MAP_CODEC_NONEMPTY.codec();
    public static final Codec<List<FluidIngredient>> LIST_CODEC = MAP_CODEC_CODEC.listOf();
    public static final Codec<List<FluidIngredient>> LIST_CODEC_NON_EMPTY = LIST_CODEC.validate(list ->
            list.isEmpty()
                    ? DataResult.error(() -> "Fluid ingredient cannot be empty, at least one item must be defined")
                    : DataResult.success(list));
    public static final Codec<FluidIngredient> CODEC = codec(true);
    public static final Codec<FluidIngredient> CODEC_NON_EMPTY = codec(false);

    public static final StreamCodec<RegistryFriendlyByteBuf, FluidIngredient> STREAM_CODEC = new StreamCodec<>() {
        private static final StreamCodec<RegistryFriendlyByteBuf, FluidIngredient> DISPATCH_CODEC =
                ByteBufCodecs.registry(NeoForgeRegistries.Keys.FLUID_INGREDIENT_TYPES)
                        .dispatch(FluidIngredient::getType, FluidIngredientType::streamCodec);
        private static final StreamCodec<RegistryFriendlyByteBuf, List<FluidStack>> FLUID_LIST_CODEC =
                FluidStack.STREAM_CODEC.apply(ByteBufCodecs.collection(java.util.ArrayList::new));

        @Override
        public void encode(RegistryFriendlyByteBuf buf, FluidIngredient ingredient) {
            if (ingredient.isSimple()) {
                FLUID_LIST_CODEC.encode(buf, Arrays.asList(ingredient.getStacks()));
            } else {
                buf.writeVarInt(-1);
                DISPATCH_CODEC.encode(buf, ingredient);
            }
        }

        @Override
        public FluidIngredient decode(RegistryFriendlyByteBuf buf) {
            int count = buf.readVarInt();
            if (count == -1) {
                return DISPATCH_CODEC.decode(buf);
            }
            return CompoundFluidIngredient.of(Stream.generate(() -> FluidStack.STREAM_CODEC.decode(buf))
                    .limit(count)
                    .map(FluidIngredient::single));
        }
    };

    private FluidStack[] stacks;

    public final FluidStack[] getStacks() {
        if (stacks == null) {
            stacks = generateStacks().collect(Collectors.toCollection(LinkedHashSet::new))
                    .toArray(FluidStack[]::new);
        }
        return stacks;
    }

    @Override
    public abstract boolean test(FluidStack stack);

    protected abstract Stream<FluidStack> generateStacks();

    public abstract boolean isSimple();

    public abstract FluidIngredientType<?> getType();

    public final boolean isEmpty() {
        return this == empty();
    }

    public final boolean hasNoFluids() {
        return getStacks().length == 0;
    }

    @Override
    public abstract int hashCode();

    @Override
    public abstract boolean equals(Object other);

    public static FluidIngredient empty() {
        return EmptyFluidIngredient.INSTANCE;
    }

    public static FluidIngredient of() {
        return empty();
    }

    public static FluidIngredient of(FluidStack... stacks) {
        return of(Arrays.stream(stacks).map(FluidStack::getFluid));
    }

    public static FluidIngredient of(Fluid... fluids) {
        return of(Arrays.stream(fluids));
    }

    private static FluidIngredient of(Stream<Fluid> fluids) {
        return CompoundFluidIngredient.of(fluids.map(FluidIngredient::single));
    }

    public static FluidIngredient single(FluidStack stack) {
        return single(stack.getFluidHolder());
    }

    public static FluidIngredient single(Fluid fluid) {
        return single(fluid.builtInRegistryHolder());
    }

    public static FluidIngredient single(Holder<Fluid> holder) {
        return new SingleFluidIngredient(holder);
    }

    public static FluidIngredient tag(net.minecraft.tags.TagKey<Fluid> tag) {
        return new TagFluidIngredient(tag);
    }

    private static MapCodec<FluidIngredient> singleOrTagCodec() {
        return NeoForgeExtraCodecs.xor(SingleFluidIngredient.CODEC, TagFluidIngredient.CODEC).xmap(
                either -> either.map(ingredient -> ingredient, ingredient -> ingredient),
                ingredient -> {
                    if (ingredient instanceof SingleFluidIngredient single) {
                        return Either.left(single);
                    }
                    if (ingredient instanceof TagFluidIngredient tag) {
                        return Either.right(tag);
                    }
                    throw new IllegalStateException("Basic fluid ingredient should be either a fluid or a tag!");
                });
    }

    private static MapCodec<FluidIngredient> makeMapCodec() {
        return NeoForgeExtraCodecs.<FluidIngredientType<?>, FluidIngredient, FluidIngredient>dispatchMapOrElse(
                NeoForgeRegistries.FLUID_INGREDIENT_TYPES.byNameCodec(),
                FluidIngredient::getType,
                FluidIngredientType::codec,
                SINGLE_OR_TAG_CODEC).xmap(
                either -> either.map(ingredient -> ingredient, ingredient -> ingredient),
                ingredient -> {
                    if (ingredient instanceof SingleFluidIngredient || ingredient instanceof TagFluidIngredient) {
                        return Either.right(ingredient);
                    }
                    return Either.left(ingredient);
                }).validate(ingredient -> ingredient.isEmpty()
                ? DataResult.error(() -> "Cannot serialize empty fluid ingredient using the map codec")
                : DataResult.success(ingredient));
    }

    private static Codec<FluidIngredient> codec(boolean allowEmpty) {
        Codec<List<FluidIngredient>> listCodec = Codec.lazyInitialized(
                () -> allowEmpty ? LIST_CODEC : LIST_CODEC_NON_EMPTY);
        return Codec.either(listCodec, MAP_CODEC_CODEC).xmap(either -> either.map(
                CompoundFluidIngredient::of, ingredient -> ingredient),
                ingredient -> {
                    if (ingredient instanceof CompoundFluidIngredient compound) {
                        return Either.left(compound.children());
                    }
                    if (ingredient.isEmpty()) {
                        return Either.left(List.of());
                    }
                    return Either.right(ingredient);
                });
    }
}
