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
package net.darkhax.bookshelf.common.api.network;

/**
 * Puzzle fallback enum for Bookshelf {@code Destination} packet direction.
 */
public enum Destination {
    SERVER_TO_CLIENT,
    CLIENT_TO_SERVER,
    BIDIRECTIONAL;

    public boolean handledByServer() {
        return this == SERVER_TO_CLIENT || this == BIDIRECTIONAL;
    }

    public boolean handledByClient() {
        return this == CLIENT_TO_SERVER || this == BIDIRECTIONAL;
    }
}
