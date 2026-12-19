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
package net.neoforged.neoforge.fluids;

import net.minecraft.network.chat.Component;

public class FluidType {

    public static final int BUCKET_VOLUME = 1000;

    private final String descriptionId;
    private final int lightLevel;
    private final int density;
    private final int viscosity;

    public FluidType(Properties properties) {
        this.descriptionId = properties.descriptionId;
        this.lightLevel = properties.lightLevel;
        this.density = properties.density;
        this.viscosity = properties.viscosity;
    }

    private static FluidType defaultType;

    public static FluidType defaultType() {
        if (defaultType == null) {
            defaultType = new FluidType(Properties.create());
        }
        return defaultType;
    }

    public int getLightLevel() {
        return lightLevel;
    }

    public int getDensity() {
        return density;
    }

    public int getViscosity() {
        return viscosity;
    }

    public Component getDescription(FluidStack stack) {
        return getDescription();
    }

    public Component getDescription() {
        return Component.translatable(descriptionId);
    }

    public String getDescriptionId() {
        return descriptionId;
    }

    public String getDescriptionId(FluidStack stack) {
        return getDescriptionId();
    }

    public static final class Properties {
        private String descriptionId = "fluid.puzzle.unknown";
        private int lightLevel;
        private int density = 1000;
        private int viscosity = 1000;

        public static Properties create() {
            return new Properties();
        }

        public Properties descriptionId(String id) {
            this.descriptionId = id;
            return this;
        }

        public Properties motionScale(double value) { return this; }
        public Properties canPushEntity(boolean value) { return this; }
        public Properties canSwim(boolean value) { return this; }
        public Properties canDrown(boolean value) { return this; }
        public Properties fallDistanceModifier(float value) { return this; }
        public Properties canExtinguish(boolean value) { return this; }
        public Properties canConvertToSource(boolean value) { return this; }
        public Properties supportsBoating(boolean value) { return this; }
        public Properties pathType(net.minecraft.world.level.pathfinder.PathType value) { return this; }
        public Properties adjacentPathType(net.minecraft.world.level.pathfinder.PathType value) { return this; }
        public Properties sound(net.neoforged.neoforge.common.SoundAction action,
                net.minecraft.sounds.SoundEvent event) { return this; }
        public Properties canHydrate(boolean value) { return this; }
        public Properties lightLevel(int value) { return this; }
        public Properties density(int value) { return this; }
        public Properties temperature(int value) { return this; }
        public Properties viscosity(int value) { return this; }
        public Properties rarity(net.minecraft.world.item.Rarity value) { return this; }
        public Properties addDripstoneDripping(float value,
                net.minecraft.core.particles.ParticleOptions particle,
                net.minecraft.world.level.block.Block block,
                net.minecraft.sounds.SoundEvent sound) { return this; }
    }
}
