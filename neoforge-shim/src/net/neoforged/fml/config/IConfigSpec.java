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
package net.neoforged.fml.config;

/** Marker for config specs; Puzzle keeps values in memory for now. */
public interface IConfigSpec {

    /** Validation hook; the shim accepts every value. */
    default void correct(com.electronwill.nightconfig.core.CommentedConfig config) {
    }

    default boolean isCorrect(com.electronwill.nightconfig.core.CommentedConfig config) {
        return true;
    }

    default boolean isCorrect(com.electronwill.nightconfig.core.UnmodifiableCommentedConfig config) {
        return true;
    }

    default boolean isEmpty() {
        return false;
    }

    default void validateSpec(ModConfig config) {
    }

    default void acceptConfig(ILoadedConfig loadedConfig) {
    }

    interface ILoadedConfig {
        com.electronwill.nightconfig.core.CommentedConfig config();

        void save();
    }
}
