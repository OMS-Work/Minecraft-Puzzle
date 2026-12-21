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
package net.minecraftforge.fluids;

import dev.puzzle.platform.forge.family.registry.RegistryService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.SoundAction;
import net.minecraftforge.common.SoundActions;

import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Fluid type properties (Forge 1.21.1 net.minecraftforge.fluids.FluidType). */
public class FluidType {

    /** One bucket's worth of fluid, in the internal fluid unit. */
    public static final int BUCKET_VOLUME = 1000;

    /** Synthetic family-registry key backing the FluidType deferred registration (round16-B). */
    public static final String FLUID_TYPE_REGISTRY = "puzzle:fluid_types";

    /**
     * Fluid tag key that marks a fluid as vaporizing on placement in an ultra-warm dimension. In
     * the real server this is resolved against the data-pack tag registry; the shim keeps the
     * registered id set as the headless mirror (see {@link #isVaporizedOnPlacement}).
     */
    public static final net.minecraft.tags.TagKey<Fluid> VAPORIZATION_TAG =
            net.minecraft.tags.TagKey.create(Registries.FLUID, ResourceLocation.parse("puzzle:vaporizes_in_ultra_warm"));

    private static FluidType DEFAULT;

    /** Registered fluid → type association (Forge: {@code Fluid.getFluidType()} back-link). */
    private static final Map<Fluid, FluidType> FLUID_TYPES = new LinkedHashMap<>();

    /** Fluid ids registered as vaporizing on placement (mirror of the vaporization tag). */
    private static final Set<String> VAPORIZING = new HashSet<>();

    static {
        // Water is the built-in vaporizing fluid; keep it in the tag mirror so the check does not
        // special-case the constant in the hot path.
        registerVaporizing(Fluids.WATER);
    }

    /**
     * Register the {@link FluidType} associated with a fluid. Mirrors the real Forge association
     * between a {@code Fluid} and its {@code FluidType}; a later registration for the same fluid
     * replaces the earlier one. Null arguments are ignored.
     *
     * <p>The association is staged through the family deferred-register service (the same
     * {@link RegistryService} that backs the Forge {@code DeferredRegister}) and landed into the
     * local lookup map, instead of a bare process-static map.
     */
    public static void register(Fluid fluid, FluidType type) {
        if (fluid == null || type == null) {
            return;
        }
        String id = fluidId(fluid);
        try {
            RegistryService<Object> service = net.minecraftforge.registries.ForgeRegistryBridge.service();
            service.register(FLUID_TYPE_REGISTRY, id, type);
        } catch (Throwable failure) {
            // The headless/test path must not break if the family service is frozen; the local
            // map remains the authoritative resolved lookup.
            System.out.println("[Puzzle] FluidType deferred register failed for " + id + ": " + failure);
        }
        FLUID_TYPES.put(fluid, type);
    }

    /**
     * Mark {@code fluid} as vaporizing on placement in an ultra-warm dimension (the headless mirror
     * of the {@link #VAPORIZATION_TAG} tag membership). Null arguments are ignored.
     */
    public static void registerVaporizing(Fluid fluid) {
        if (fluid == null) {
            return;
        }
        VAPORIZING.add(fluidId(fluid));
    }

    /** Whether the given fluid id is in the vaporization-tag mirror. */
    public static boolean isVaporizingId(String id) {
        return id != null && VAPORIZING.contains(id);
    }

    /** Resolved fluid → type snapshot (introspection / diagnostics). */
    public static Map<Fluid, FluidType> registeredFluidTypes() {
        return Collections.unmodifiableMap(FLUID_TYPES);
    }

    private static String fluidId(Fluid fluid) {
        try {
            Holder.Reference<Fluid> holder = fluid.builtInRegistryHolder();
            if (holder != null && holder.key() != null) {
                return holder.key().location().toString();
            }
        } catch (Throwable ignored) {
            // Fall through to the identity string.
        }
        return String.valueOf(fluid);
    }

    /**
     * Shared fallback type for a stack whose fluid has no registered type. The real Forge resolves
     * the type through {@code Fluid.getFluidType()}; this lane keeps a static fluid→type registry
     * ({@link #register(Fluid, FluidType)}) and falls back to the shared default when no entry
     * exists.
     */
    public static FluidType forStack(FluidStack stack) {
        if (stack == null || stack.isEmpty()) {
            return defaultType();
        }
        FluidType registered = FLUID_TYPES.get(stack.getRawFluid());
        return registered != null ? registered : defaultType();
    }

    /** The shared fallback type (self-test / diagnostics accessor). */
    public static FluidType defaultType() {
        if (DEFAULT == null) {
            DEFAULT = new FluidType(Properties.create());
        }
        return DEFAULT;
    }

    protected final String descriptionId;
    protected final int lightLevel;
    protected final int density;
    protected final int temperature;
    protected final int viscosity;
    protected final Rarity rarity;
    protected final boolean canPushEntity;
    protected final boolean canSwim;
    protected final boolean canDrown;
    protected final boolean canExtinguish;
    protected final boolean canConvertToSource;
    protected final boolean supportsBoating;

    /** Per-action sound overrides for this fluid type (Forge 1.21.1 {@code sounds} map). */
    protected final Map<SoundAction, SoundEvent> sounds = new LinkedHashMap<>();

    public FluidType(Properties properties) {
        this.descriptionId = properties.descriptionId;
        this.lightLevel = properties.lightLevel;
        this.density = properties.density;
        this.temperature = properties.temperature;
        this.viscosity = properties.viscosity;
        this.rarity = properties.rarity;
        this.canPushEntity = properties.canPushEntity;
        this.canSwim = properties.canSwim;
        this.canDrown = properties.canDrown;
        this.canExtinguish = properties.canExtinguish;
        this.canConvertToSource = properties.canConvertToSource;
        this.supportsBoating = properties.supportsBoating;
    }

    public Component getDescription() {
        return Component.translatable(descriptionId);
    }

    public String getDescriptionId() {
        return descriptionId;
    }

    public int getLightLevel() {
        return lightLevel;
    }

    public int getDensity() {
        return density;
    }

    public int getTemperature() {
        return temperature;
    }

    public int getViscosity() {
        return viscosity;
    }

    public Rarity getRarity() {
        return rarity;
    }

    public boolean canPushEntity() {
        return canPushEntity;
    }

    public boolean canSwim() {
        return canSwim;
    }

    public boolean canDrown() {
        return canDrown;
    }

    public boolean canExtinguish() {
        return canExtinguish;
    }

    public boolean canConvertToSource() {
        return canConvertToSource;
    }

    public boolean supportsBoating() {
        return supportsBoating;
    }

    public Component getDescription(FluidStack stack) {
        return getDescription();
    }

    public String getDescriptionId(FluidStack stack) {
        return getDescriptionId();
    }

    public int getLightLevel(FluidStack stack) {
        return getLightLevel();
    }

    public int getDensity(FluidStack stack) {
        return getDensity();
    }

    public int getTemperature(FluidStack stack) {
        return getTemperature();
    }

    public int getViscosity(FluidStack stack) {
        return getViscosity();
    }

    public Rarity getRarity(FluidStack stack) {
        return getRarity();
    }

    /** The configured sound override for {@code action}, or {@code null} when none. */
    public SoundEvent getSound(SoundAction action) {
        return sounds.get(action);
    }

    /** Stack-aware sound lookup; the per-type override takes precedence over the built-in default. */
    public SoundEvent getSound(FluidStack stack, SoundAction action) {
        SoundEvent configured = getSound(action);
        if (configured != null) {
            return configured;
        }
        return defaultSound(stack, action);
    }

    /**
     * Whether the fluid can be placed at {@code pos} in {@code level} (reference Forge shape:
     * the legacy block of the placement state is not air).
     */
    public final boolean canBePlacedInLevel(BlockAndTintGetter level, BlockPos pos, FluidStack stack) {
        return canBePlacedInLevel(level, pos, getStateForPlacement(level, pos, stack));
    }

    public final boolean canBePlacedInLevel(BlockAndTintGetter level, BlockPos pos, FluidState state) {
        return !getBlockForFluidState(level, pos, state).isAir();
    }

    /** The fluid state that would be placed for {@code stack} in the world. */
    public FluidState getStateForPlacement(BlockAndTintGetter level, BlockPos pos, FluidStack stack) {
        return stack.getFluid().defaultFluidState();
    }

    /** The legacy block state backing the fluid state in the world. */
    public BlockState getBlockForFluidState(BlockAndTintGetter level, BlockPos pos, FluidState state) {
        return state.createLegacyBlock();
    }

    /**
     * Whether the fluid vaporizes the moment it is placed (reference Forge: water in the Nether).
     * The check mirrors vanilla: the dimension is {@linkplain DimensionType#ultraWarm() ultra warm}
     * and the fluid belongs to the vaporization tag. The tag membership is mirrored by
     * {@link #registerVaporizing(Fluid)}; on the real server the data-pack tag registry is the
     * authoritative source, while this shim keeps the registered id set for the headless path.
     */
    public boolean isVaporizedOnPlacement(Level level, BlockPos pos, FluidStack stack) {
        if (level == null || stack == null || stack.isEmpty()) {
            return false;
        }
        DimensionType dimension = level.dimensionType();
        if (dimension == null || !dimension.ultraWarm()) {
            return false;
        }
        Fluid fluid = stack.getFluid();
        if (fluid == Fluids.WATER) {
            return true;
        }
        try {
            Holder.Reference<Fluid> holder = fluid.builtInRegistryHolder();
            return holder != null && holder.key() != null
                    && isVaporizingId(holder.key().location().toString());
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** Play the vaporization sound when the fluid vaporizes on placement. */
    public void onVaporize(Player player, Level level, BlockPos pos, FluidStack stack) {
        if (level == null) {
            return;
        }
        SoundEvent sound = getSound(stack, SoundActions.FLUID_VAPORIZE);
        if (sound == null) {
            sound = SoundEvents.FIRE_EXTINGUISH;
        }
        level.playSound(player, pos, sound, SoundSource.BLOCKS, 0.5F, 2.6F);
    }

    private static SoundEvent defaultSound(FluidStack stack, SoundAction action) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        var fluid = stack.getFluid();
        if (action == SoundActions.FLUID_VAPORIZE && fluid == net.minecraft.world.level.material.Fluids.WATER) {
            // Reference Forge registers FLUID_VAPORIZE -> FIRE_EXTINGUISH on the default water type;
            // without this branch the water default would fall through to BUCKET_EMPTY.
            return SoundEvents.FIRE_EXTINGUISH;
        }
        if (fluid == net.minecraft.world.level.material.Fluids.WATER) {
            return action == SoundActions.BUCKET_FILL ? SoundEvents.BUCKET_FILL : SoundEvents.BUCKET_EMPTY;
        }
        if (fluid == net.minecraft.world.level.material.Fluids.LAVA) {
            return action == SoundActions.BUCKET_FILL ? SoundEvents.BUCKET_FILL_LAVA : SoundEvents.BUCKET_EMPTY_LAVA;
        }
        return null;
    }

    /** Builder for {@link FluidType}; mirrors the real Forge {@code Properties} fluent shape. */
    public static final class Properties {
        private String descriptionId = "fluid.puzzle.unknown";
        private int lightLevel;
        private int density = 1000;
        private int temperature = 300;
        private int viscosity = 1000;
        private Rarity rarity = Rarity.COMMON;
        private boolean canPushEntity = true;
        private boolean canSwim = true;
        private boolean canDrown = true;
        private boolean canExtinguish;
        private boolean canConvertToSource;
        private boolean supportsBoating;

        public static Properties create() {
            return new Properties();
        }

        public Properties descriptionId(String id) {
            this.descriptionId = id;
            return this;
        }

        public Properties lightLevel(int value) {
            this.lightLevel = value;
            return this;
        }

        public Properties density(int value) {
            this.density = value;
            return this;
        }

        public Properties temperature(int value) {
            this.temperature = value;
            return this;
        }

        public Properties viscosity(int value) {
            this.viscosity = value;
            return this;
        }

        public Properties rarity(Rarity value) {
            this.rarity = value;
            return this;
        }

        public Properties motionScale(double value) {
            return this;
        }

        public Properties canPushEntity(boolean value) {
            this.canPushEntity = value;
            return this;
        }

        public Properties canSwim(boolean value) {
            this.canSwim = value;
            return this;
        }

        public Properties canDrown(boolean value) {
            this.canDrown = value;
            return this;
        }

        public Properties fallDistanceModifier(float value) {
            return this;
        }

        public Properties canExtinguish(boolean value) {
            this.canExtinguish = value;
            return this;
        }

        public Properties canConvertToSource(boolean value) {
            this.canConvertToSource = value;
            return this;
        }

        public Properties supportsBoating(boolean value) {
            this.supportsBoating = value;
            return this;
        }

        public Properties canHydrate(boolean value) {
            return this;
        }

        public Properties pathType(net.minecraft.world.level.pathfinder.PathType value) {
            return this;
        }

        public Properties adjacentPathType(net.minecraft.world.level.pathfinder.PathType value) {
            return this;
        }
    }
}
