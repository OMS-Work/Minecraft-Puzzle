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
package dev.puzzle.platform.forge.family.network;

/** 消息传输方向（Forge 系网络契约，重构方案 §3.5 网络子系统）。 */
public enum NetworkDirection {

    /** Server -> client (play phase). */
    SERVER_TO_CLIENT,

    /** Client -> server (play phase). */
    CLIENT_TO_SERVER,

    /** Bidirectional: the same message type may travel either way. */
    BIDIRECTIONAL;

    /** Whether this direction accepts messages travelling the given way. */
    public boolean accepts(NetworkDirection other) {
        return this == BIDIRECTIONAL || this == other;
    }
}
