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

import net.minecraft.data.DataProvider;

/** Datagen-only data map provider. */
public abstract class DataMapProvider implements DataProvider {

    protected Builder builder(net.neoforged.neoforge.registries.datamaps.DataMapType<?, ?> type) {
        return new Builder();
    }

    public static class Builder {

        public Builder add(Object key, Object value, boolean replace) {
            return this;
        }

        public Builder add(Object key, Object value) {
            return this;
        }
    }
}
