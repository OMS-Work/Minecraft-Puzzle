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
package net.minecraftforge.fluids;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Rarity;

/**
 * Fluid type properties (Forge 1.21.1 {@code net.minecraftforge.fluids.FluidType}).
 *
 * <p>Holds the static display/physical attributes a fluid declares: description id, light level,
 * density, temperature, viscosity and rarity. Behavioural hooks (entity movement, path types,
 * sounds, boating) are accepted through the {@link Properties} builder and retained as flags;
 * the block/entity interaction paths are not modeled in this lane (see honest limits).</p>
 */
public class FluidType {

    /** One bucket's worth of fluid, in the internal fluid unit. */
    public static final int BUCKET_VOLUME = 1000;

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
