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
package net.minecraftforge.network;

/**
 * Forge 消息方向（1.21.1 {@code SimpleChannel} 形状）。
 *
 * <p>映射到家族内核的中性方向枚举；本枚举只做平台侧语义标签，不承载真实连接。为避免与家族类型
 * 同名简单名冲突，家族类型一律以全限定名引用。</p>
 */
public enum NetworkDirection {

    /** Server -> client. */
    SERVER_TO_CLIENT(dev.puzzle.platform.forge.family.network.NetworkDirection.SERVER_TO_CLIENT),

    /** Client -> server. */
    CLIENT_TO_SERVER(dev.puzzle.platform.forge.family.network.NetworkDirection.CLIENT_TO_SERVER),

    /** Bidirectional. */
    BIDIRECTIONAL(dev.puzzle.platform.forge.family.network.NetworkDirection.BIDIRECTIONAL);

    private final dev.puzzle.platform.forge.family.network.NetworkDirection family;

    NetworkDirection(dev.puzzle.platform.forge.family.network.NetworkDirection family) {
        this.family = family;
    }

    /** Family-neutral direction this Forge direction maps to. */
    public dev.puzzle.platform.forge.family.network.NetworkDirection toFamily() {
        return family;
    }
}
