/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common.data;

import java.util.ArrayList;
import java.util.List;

/** Sound definition json model. */
public class SoundDefinition {

    private final List<Sound> sounds = new ArrayList<>();
    private boolean replace;

    public SoundDefinition with(Sound sound) {
        sounds.add(sound);
        return this;
    }

    public SoundDefinition replace(boolean replace) {
        this.replace = replace;
        return this;
    }

    public static Sound sound(String name) {
        return new Sound(name);
    }

    public static class Sound {
        private final String name;

        public Sound(String name) {
            this.name = name;
        }

        public Sound volume(float volume) {
            return this;
        }

        public Sound pitch(float pitch) {
            return this;
        }

        public Sound weight(int weight) {
            return this;
        }

        public Sound stream() {
            return this;
        }

        public Sound attenuationDistance(int distance) {
            return this;
        }

        public Sound preload(boolean preload) {
            return this;
        }

        public Sound type(SoundType type) {
            return this;
        }
    }

    public enum SoundType {
        FILE,
        SOUND_EVENT
    }
}
