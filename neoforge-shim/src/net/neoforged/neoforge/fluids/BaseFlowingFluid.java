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

import net.minecraft.world.level.material.FlowingFluid;

/** Base class for NeoForge fluids. */
public abstract class BaseFlowingFluid extends FlowingFluid {

    protected final Properties properties;

    public BaseFlowingFluid(Properties properties) {
        this.properties = properties;
    }

    public FluidType getFluidType() {
        Object type = properties == null || properties.type == null ? null : properties.type.get();
        return type instanceof FluidType fluidType ? fluidType : FluidType.defaultType();
    }

    @Override
    protected void createFluidStateDefinition(
            net.minecraft.world.level.block.state.StateDefinition.Builder<
                    net.minecraft.world.level.material.Fluid,
                    net.minecraft.world.level.material.FluidState> builder) {
        super.createFluidStateDefinition(builder);
        // Subclasses that add LEVEL themselves (e.g. Changed's own Flowing) must not get it twice.
        for (java.lang.reflect.Method method : getClass().getDeclaredMethods()) {
            if (method.getName().equals("createFluidStateDefinition")) {
                return;
            }
        }
        builder.add(LEVEL);
    }

    @Override
    public net.minecraft.world.level.material.Fluid getSource() {
        net.minecraft.world.level.material.Fluid fluid =
                resolve(properties == null ? null : properties.source());
        return fluid != null ? fluid : this;
    }

    @Override
    public net.minecraft.world.level.material.Fluid getFlowing() {
        net.minecraft.world.level.material.Fluid fluid =
                resolve(properties == null ? null : properties.flowing());
        return fluid != null ? fluid : this;
    }

    @Override
    public net.minecraft.world.item.Item getBucket() {
        Object bucket = properties == null ? null : properties.bucket();
        return bucket instanceof net.minecraft.world.item.Item item ? item : net.minecraft.world.item.Items.AIR;
    }

    @Override
    protected net.minecraft.world.level.block.state.BlockState createLegacyBlock(
            net.minecraft.world.level.material.FluidState state) {
        Object block = properties == null || properties.block() == null ? null : properties.block().get();
        if (block instanceof net.minecraft.world.level.block.LiquidBlock liquidBlock) {
            return liquidBlock.defaultBlockState().setValue(
                    net.minecraft.world.level.block.LiquidBlock.LEVEL,
                    net.minecraft.world.level.material.FlowingFluid.getLegacyLevel(state));
        }
        return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
    }

    private static net.minecraft.world.level.material.Fluid resolve(Object value) {
        return value instanceof net.minecraft.world.level.material.Fluid fluid ? fluid : null;
    }

    /** Fluid configuration holder (builder-style). */
    public static class Properties {

        private java.util.function.Supplier<?> type;
        private java.util.function.Supplier<?> source;
        private java.util.function.Supplier<?> flowing;
        private java.util.function.Supplier<?> bucket;
        private java.util.function.Supplier<?> block;

        public Properties() {
        }

        public java.util.function.Supplier<?> source() {
            return source;
        }

        public java.util.function.Supplier<?> flowing() {
            return flowing;
        }

        public java.util.function.Supplier<?> bucket() {
            return bucket;
        }

        public java.util.function.Supplier<?> block() {
            return block;
        }

        public Properties(java.util.function.Supplier<?> type,
                          java.util.function.Supplier<?> stillFluid,
                          java.util.function.Supplier<?> flowingFluid) {
            this.type = type;
            this.source = stillFluid;
            this.flowing = flowingFluid;
        }

        public Properties fluidProperties(java.util.function.Consumer<Properties> consumer) {
            consumer.accept(this);
            return this;
        }

        public Properties block(java.util.function.Supplier<?> block) {
            this.block = block;
            return this;
        }

        public Properties bucket(java.util.function.Supplier<?> bucket) {
            this.bucket = bucket;
            return this;
        }

        public Properties source(java.util.function.Supplier<?> source) {
            this.source = source;
            return this;
        }

        public Properties flowing(java.util.function.Supplier<?> flowing) {
            this.flowing = flowing;
            return this;
        }

        public Properties slopeFindDistance(int distance) {
            return this;
        }

        public Properties levelDecreasePerBlock(int decrease) {
            return this;
        }

        public Properties tickRate(int rate) {
            return this;
        }

        public Properties blastResistance(float resistance) {
            return this;
        }

        public Properties explosionResistance(float resistance) {
            return this;
        }
    }

    public static class Source extends BaseFlowingFluid {
        public Source(Properties properties) {
            super(properties);
        }

        @Override
        public boolean isSource(net.minecraft.world.level.material.FluidState state) {
            return true;
        }

        @Override
        public int getAmount(net.minecraft.world.level.material.FluidState state) {
            return 8;
        }

        @Override
        protected int getSlopeFindDistance(net.minecraft.world.level.LevelReader level) {
            return 4;
        }

        @Override
        protected int getDropOff(net.minecraft.world.level.LevelReader level) {
            return 1;
        }

        @Override
        public boolean isSame(net.minecraft.world.level.material.Fluid fluid) {
            return fluid == this || fluid == getFlowing();
        }

        @Override
        public float getExplosionResistance() {
            return 100.0F;
        }

        @Override
        public int getTickDelay(net.minecraft.world.level.LevelReader level) {
            return 5;
        }

        @Override
        public boolean canBeReplacedWith(net.minecraft.world.level.material.FluidState state,
                net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos,
                net.minecraft.world.level.material.Fluid fluid, net.minecraft.core.Direction direction) {
            return false;
        }

        @Override
        public net.minecraft.world.level.block.state.BlockState createLegacyBlock(
                net.minecraft.world.level.material.FluidState state) {
            return super.createLegacyBlock(state);
        }

        @Override
        protected void beforeDestroyingBlock(net.minecraft.world.level.LevelAccessor level,
                net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        }

        @Override
        protected boolean canConvertToSource(net.minecraft.world.level.Level level) {
            return false;
        }
    }

    public static class Flowing extends BaseFlowingFluid {
        public Flowing(Properties properties) {
            super(properties);
        }

        @Override
        public boolean isSource(net.minecraft.world.level.material.FluidState state) {
            return false;
        }

        @Override
        public int getAmount(net.minecraft.world.level.material.FluidState state) {
            Object level = state.getValue(net.minecraft.world.level.material.FlowingFluid.LEVEL);
            return level instanceof Integer value ? value : 1;
        }

        @Override
        protected int getSlopeFindDistance(net.minecraft.world.level.LevelReader level) {
            return 4;
        }

        @Override
        protected int getDropOff(net.minecraft.world.level.LevelReader level) {
            return 1;
        }

        @Override
        public boolean isSame(net.minecraft.world.level.material.Fluid fluid) {
            return fluid == this || fluid == getSource();
        }

        @Override
        public float getExplosionResistance() {
            return 100.0F;
        }

        @Override
        public int getTickDelay(net.minecraft.world.level.LevelReader level) {
            return 5;
        }

        @Override
        public boolean canBeReplacedWith(net.minecraft.world.level.material.FluidState state,
                net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos,
                net.minecraft.world.level.material.Fluid fluid, net.minecraft.core.Direction direction) {
            return false;
        }

        @Override
        public net.minecraft.world.level.block.state.BlockState createLegacyBlock(
                net.minecraft.world.level.material.FluidState state) {
            return super.createLegacyBlock(state);
        }

        @Override
        protected void beforeDestroyingBlock(net.minecraft.world.level.LevelAccessor level,
                net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        }

        @Override
        protected boolean canConvertToSource(net.minecraft.world.level.Level level) {
            return false;
        }
    }
}
