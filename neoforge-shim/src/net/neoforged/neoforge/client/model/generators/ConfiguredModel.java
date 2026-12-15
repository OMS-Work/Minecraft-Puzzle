/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
