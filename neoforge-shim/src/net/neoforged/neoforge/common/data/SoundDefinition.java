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
