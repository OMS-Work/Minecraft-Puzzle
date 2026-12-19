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
package net.neoforged.neoforge.fluids;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.PatchedDataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.MutableDataComponentHolder;
import org.slf4j.Logger;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

/** A stack of fluid with data components. */
public final class FluidStack implements MutableDataComponentHolder {
    public static final Codec<Holder<Fluid>> FLUID_NON_EMPTY_CODEC = BuiltInRegistries.FLUID
            .holderByNameCodec()
            .validate(holder -> holder.is(Fluids.EMPTY.builtInRegistryHolder())
                    ? DataResult.error(() -> "Fluid must not be minecraft:empty")
                    : DataResult.success(holder));

    public static final Codec<FluidStack> CODEC = Codec.lazyInitialized(() -> RecordCodecBuilder.create(instance ->
            instance.group(
                    FLUID_NON_EMPTY_CODEC.fieldOf("id").forGetter(stack -> stack.fluid.builtInRegistryHolder()),
                    ExtraCodecs.POSITIVE_INT.fieldOf("amount").forGetter(FluidStack::getAmount),
                    DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY)
                            .forGetter(FluidStack::getComponentsPatch)
            ).apply(instance, (holder, amount, patch) -> new FluidStack(holder, amount, patch))));

    public static final FluidStack EMPTY = new FluidStack((Void) null);

    public static final Codec<FluidStack> OPTIONAL_CODEC = ExtraCodecs.optionalEmptyMap(CODEC)
            .xmap(optional -> optional.orElse(EMPTY),
                    stack -> stack.isEmpty() ? Optional.empty() : Optional.of(stack));

    public static final StreamCodec<RegistryFriendlyByteBuf, FluidStack> OPTIONAL_STREAM_CODEC = new StreamCodec<>() {
        private static final StreamCodec<RegistryFriendlyByteBuf, Holder<Fluid>> FLUID_STREAM_CODEC =
                ByteBufCodecs.holderRegistry(Registries.FLUID);

        @Override
        public FluidStack decode(RegistryFriendlyByteBuf buf) {
            int amount = buf.readVarInt();
            if (amount <= 0) {
                return EMPTY;
            }
            Holder<Fluid> fluid = FLUID_STREAM_CODEC.decode(buf);
            DataComponentPatch patch = DataComponentPatch.STREAM_CODEC.decode(buf);
            return new FluidStack(fluid, amount, patch);
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, FluidStack stack) {
            if (stack.isEmpty()) {
                buf.writeVarInt(0);
            } else {
                buf.writeVarInt(stack.getAmount());
                FLUID_STREAM_CODEC.encode(buf, stack.getFluidHolder());
                DataComponentPatch.STREAM_CODEC.encode(buf, stack.components.asPatch());
            }
        }
    };

    public static final StreamCodec<RegistryFriendlyByteBuf, FluidStack> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public FluidStack decode(RegistryFriendlyByteBuf buf) {
            FluidStack stack = OPTIONAL_STREAM_CODEC.decode(buf);
            if (stack.isEmpty()) {
                throw new DecoderException("Empty FluidStack not allowed");
            }
            return stack;
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, FluidStack stack) {
            if (stack.isEmpty()) {
                throw new EncoderException("Empty FluidStack not allowed");
            }
            OPTIONAL_STREAM_CODEC.encode(buf, stack);
        }
    };

    private static final Logger LOGGER = LogUtils.getLogger();

    private int amount;
    private final Fluid fluid;
    private final PatchedDataComponentMap components;

    public static Codec<FluidStack> fixedAmountCodec(int amount) {
        return RecordCodecBuilder.create(instance -> instance.group(
                FLUID_NON_EMPTY_CODEC.fieldOf("id").forGetter(stack -> stack.fluid.builtInRegistryHolder()),
                DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY)
                        .forGetter(FluidStack::getComponentsPatch)
        ).apply(instance, (holder, patch) -> new FluidStack(holder, amount, patch)));
    }

    public PatchedDataComponentMap getComponents() {
        return components;
    }

    public DataComponentPatch getComponentsPatch() {
        return isEmpty() ? DataComponentPatch.EMPTY : components.asPatch();
    }

    public boolean isComponentsPatchEmpty() {
        return isEmpty() || components.asPatch().isEmpty();
    }

    public FluidStack(Holder<Fluid> fluid, int amount, DataComponentPatch patch) {
        this(fluid.value(), amount, PatchedDataComponentMap.fromPatch(DataComponentMap.EMPTY, patch));
    }

    public FluidStack(Holder<Fluid> fluid, int amount) {
        this(fluid.value(), amount);
    }

    public FluidStack(Fluid fluid, int amount) {
        this(fluid, amount, new PatchedDataComponentMap(DataComponentMap.EMPTY));
    }

    private FluidStack(Fluid fluid, int amount, PatchedDataComponentMap components) {
        this.fluid = fluid;
        this.amount = amount;
        this.components = components;
    }

    private FluidStack(Void ignored) {
        this.fluid = Fluids.EMPTY;
        this.amount = 0;
        this.components = new PatchedDataComponentMap(DataComponentMap.EMPTY);
    }

    public static Optional<FluidStack> parse(HolderLookup.Provider provider, Tag tag) {
        return CODEC.parse(provider.createSerializationContext(NbtOps.INSTANCE), tag)
                .resultOrPartial(error -> LOGGER.error("Tried to load invalid fluid: '{}'", error));
    }

    public static FluidStack parseOptional(HolderLookup.Provider provider, CompoundTag tag) {
        return tag.isEmpty() ? EMPTY : parse(provider, tag).orElse(EMPTY);
    }

    public boolean isEmpty() {
        return this == EMPTY || fluid == Fluids.EMPTY || amount <= 0;
    }

    public FluidStack split(int amount) {
        int take = Math.min(amount, this.amount);
        FluidStack result = copyWithAmount(take);
        shrink(take);
        return result;
    }

    public FluidStack copyAndClear() {
        if (isEmpty()) {
            return EMPTY;
        }
        FluidStack copy = copy();
        setAmount(0);
        return copy;
    }

    public Fluid getFluid() {
        return fluid;
    }

    public Holder<Fluid> getFluidHolder() {
        return fluid.builtInRegistryHolder();
    }

    public boolean is(TagKey<Fluid> tag) {
        return getFluid().builtInRegistryHolder().is(tag);
    }

    public boolean is(Fluid fluid) {
        return getFluid() == fluid;
    }

    public boolean is(Predicate<Holder<Fluid>> predicate) {
        return predicate.test(getFluidHolder());
    }

    public boolean is(Holder<Fluid> holder) {
        return getFluid() == holder.value();
    }

    public boolean is(HolderSet<Fluid> set) {
        return set.contains(getFluidHolder());
    }

    public Stream<TagKey<Fluid>> getTags() {
        return getFluid().builtInRegistryHolder().tags();
    }

    public Tag save(HolderLookup.Provider provider, Tag prefix) {
        if (isEmpty()) {
            throw new IllegalStateException("Cannot encode empty FluidStack");
        }
        return CODEC.encode(this, provider.createSerializationContext(NbtOps.INSTANCE), prefix)
                .result().orElseThrow(() -> new IllegalStateException("Could not encode FluidStack"));
    }

    public Tag save(HolderLookup.Provider provider) {
        return save(provider, new CompoundTag());
    }

    public Tag saveOptional(HolderLookup.Provider provider) {
        return isEmpty() ? new CompoundTag() : save(provider, new CompoundTag());
    }

    public FluidStack copy() {
        if (isEmpty()) {
            return EMPTY;
        }
        return new FluidStack(fluid, amount, components.copy());
    }

    public FluidStack copyWithAmount(int newAmount) {
        if (isEmpty()) {
            return EMPTY;
        }
        FluidStack copy = copy();
        copy.setAmount(newAmount);
        return copy;
    }

    public static boolean matches(FluidStack a, FluidStack b) {
        if (a == b) {
            return true;
        }
        return a.getAmount() == b.getAmount() && isSameFluidSameComponents(a, b);
    }

    public static boolean isSameFluid(FluidStack a, FluidStack b) {
        return a.getFluid() == b.getFluid();
    }

    public static boolean isSameFluidSameComponents(FluidStack a, FluidStack b) {
        if (a.getFluid() != b.getFluid()) {
            return false;
        }
        if (a.isEmpty() && b.isEmpty()) {
            return true;
        }
        return Objects.equals(a.components, b.components);
    }

    public static MapCodec<FluidStack> lenientOtionalFieldOf(String name) {
        return CODEC.lenientOptionalFieldOf(name).xmap(
                optional -> optional.orElse(EMPTY),
                stack -> stack.isEmpty() ? Optional.empty() : Optional.of(stack));
    }

    public static int hashFluidAndComponents(FluidStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        return 31 * (31 + stack.getFluid().hashCode()) + stack.getComponents().hashCode();
    }

    public String getDescriptionId() {
        return getFluidType().getDescriptionId(this);
    }

    @Override
    public String toString() {
        return isEmpty() ? "FluidStack{EMPTY}" : amount + " " + BuiltInRegistries.FLUID.getKey(fluid);
    }

    @Override
    public <T> T set(DataComponentType<? super T> type, T value) {
        return components.set(type, value);
    }

    @Override
    public <T> T remove(DataComponentType<? extends T> type) {
        return components.remove(type);
    }

    @Override
    public void applyComponents(DataComponentPatch patch) {
        components.applyPatch(patch);
    }

    @Override
    public void applyComponents(DataComponentMap components) {
        this.components.setAll(components);
    }

    public Component getHoverName() {
        return getFluidType().getDescription(this);
    }

    public int getAmount() {
        return amount;
    }

    public void setAmount(int amount) {
        this.amount = amount;
    }

    public void limitSize(int size) {
        if (!isEmpty() && getAmount() > size) {
            setAmount(size);
        }
    }

    public void grow(int amount) {
        this.amount += amount;
    }

    public void shrink(int amount) {
        this.amount -= amount;
    }

    public FluidType getFluidType() {
        return FluidType.defaultType();
    }

    public boolean is(FluidType type) {
        return getFluidType() == type;
    }

    public Component getDisplayName() {
        return getHoverName();
    }

    public String getTranslationKey() {
        return getFluidType().getDescriptionId(this);
    }

    public boolean isFluidEqual(FluidStack other) {
        return isSameFluidSameComponents(this, other);
    }

    public static boolean areFluidStackTagsEqual(FluidStack a, FluidStack b) {
        return Objects.equals(a.components, b.components);
    }

    public boolean containsFluid(FluidStack other) {
        return isFluidEqual(other) && amount >= other.amount;
    }

    public boolean isFluidStackIdentical(FluidStack other) {
        return matches(this, other);
    }

    public boolean isFluidEqual(ItemStack stack) {
        return FluidUtil.getFluidContained(stack).map(this::isFluidEqual).orElse(false);
    }

}
