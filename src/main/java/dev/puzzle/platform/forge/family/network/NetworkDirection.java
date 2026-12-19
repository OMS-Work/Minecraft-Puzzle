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
package dev.puzzle.platform.forge.family.network;

/**
 * 消息传输方向（Forge 系网络契约，重构方案 §3.5 网络子系统）。
 *
 * <p>本枚举是家族内核的中性描述，不引用任何平台/原版类型；具体的 {@code SimpleChannel} /
 * payload registrar 适配器在 shim 层把方向映射到 Forge/NeoForge 的发送语义。</p>
 */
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
