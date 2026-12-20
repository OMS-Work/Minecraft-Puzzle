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
package dev.architectury.registry.registries;

import dev.architectury.registry.registries.options.RegistrarOption;

/**
 * Architectury registrar builder (shape follows 13.x
 * {@code dev.architectury.registry.registries.RegistrarBuilder}).
 *
 * @param <T> registered value type
 */
public interface RegistrarBuilder<T> {

    /** Build the registrar with the options collected so far. */
    Registrar<T> build();

    /** Add a registrar option (option kinds are not bridged in this slice). */
    RegistrarBuilder<T> option(RegistrarOption option);

    /** Sync the registrar entries to connected clients (shape hook; no-op here). */
    default RegistrarBuilder<T> syncToClients() {
        return this;
    }
}
