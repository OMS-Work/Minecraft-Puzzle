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

/** Minimal NeoForge LoadedConfig surface. */
public class LoadedConfig implements IConfigSpec.ILoadedConfig {

    private final Object data;
    private final java.nio.file.Path path;

    public LoadedConfig(com.electronwill.nightconfig.core.CommentedConfig config,
                        java.nio.file.Path path, ModConfig modConfig) {
        this.data = config;
        this.path = path;
    }

    public LoadedConfig(Object data) {
        this.data = data;
        this.path = null;
    }

    public java.nio.file.Path path() {
        return path;
    }

    public Object getConfigData() {
        return data;
    }

    @Override
    public com.electronwill.nightconfig.core.CommentedConfig config() {
        if (data instanceof com.electronwill.nightconfig.core.CommentedConfig config) {
            return config;
        }
        return com.electronwill.nightconfig.core.CommentedConfig.inMemory();
    }

    @Override
    public void save() {
    }
}
