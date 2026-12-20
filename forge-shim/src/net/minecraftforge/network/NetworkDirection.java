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
