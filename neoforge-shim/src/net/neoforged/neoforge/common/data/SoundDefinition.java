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
