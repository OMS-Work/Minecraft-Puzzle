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
package net.neoforged.neoforge.client.model.generators;

/** A model file plus the rotations it is rendered with. */
public class ConfiguredModel {

    public final ModelFile model;
    public final int rotationX;
    public final int rotationY;
    public final boolean uvLock;
    public final int weight;

    public ConfiguredModel(ModelFile model, int rotationX, int rotationY, boolean uvLock, int weight) {
        this.model = model;
        this.rotationX = rotationX;
        this.rotationY = rotationY;
        this.uvLock = uvLock;
        this.weight = weight;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static ConfiguredModel[] allYRotations(ModelFile model, int rotationX, boolean uvLock) {
        ConfiguredModel[] models = new ConfiguredModel[4];
        for (int y = 0; y < 4; y++) {
            models[y] = new ConfiguredModel(model, rotationX, y * 90, uvLock, 1);
        }
        return models;
    }

    public static class Builder {

        private ModelFile model;
        private int rotationX;
        private int rotationY;
        private boolean uvLock;
        private int weight = 1;

        public Builder modelFile(ModelFile model) {
            this.model = model;
            return this;
        }

        public Builder rotationX(int rotationX) {
            this.rotationX = rotationX;
            return this;
        }

        public Builder rotationY(int rotationY) {
            this.rotationY = rotationY;
            return this;
        }

        public Builder uvLock(boolean uvLock) {
            this.uvLock = uvLock;
            return this;
        }

        public Builder weight(int weight) {
            this.weight = weight;
            return this;
        }

        public Builder addModel() {
            return this;
        }

        public ConfiguredModel[] build() {
            return new ConfiguredModel[]{new ConfiguredModel(model, rotationX, rotationY, uvLock, weight)};
        }
    }
}
