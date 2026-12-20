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
package dev.puzzle.platform.forge.family.config;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * 专用服务端 → 客户端的配置档同步消息（家族内核中性契约）。
 *
 * <p>对齐真实 Forge 语义：SERVER 档由服务端在玩家登录/配置阶段把已加载的规格值快照下发到
 * 客户端，客户端把快照应用到本地同名规格（不落盘）。消息只携带中性字符串形态：档位名、
 * 文件名与 {@code 路径 -> 字符串值} 快照；具体类型由接收侧规格按默认值类型纠偏。</p>
 *
 * <p><b>诚实限制</b>：当前派发只走家族频道（同 JVM loopback 队列 / 已挂传输）；真实 Minecraft
 * 客户端↔服务端 Netty 通道桥接仍属后续波次，按收件人（单玩家）路由尚未实现。本类型不引用
 * 任何 Forge / 原版类型。</p>
 *
 * @param modId   所属模组标识
 * @param type    档位名（{@code COMMON} / {@code CLIENT} / {@code SERVER} / {@code STARTUP}）
 * @param fileName 配置文件名（如 {@code modid-server.toml}）
 * @param snapshot 配置路径（以 {@code .} 连接）到字符串值的有序快照
 */
public record ConfigSyncMessage(String modId, String type, String fileName,
                                Map<String, String> snapshot) {

    public ConfigSyncMessage {
        Objects.requireNonNull(modId, "modId");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(fileName, "fileName");
        snapshot = snapshot == null ? Map.of() : Map.copyOf(snapshot);
    }

    /** Build an empty mutable snapshot for message construction. */
    public static Map<String, String> newSnapshot() {
        return new LinkedHashMap<>();
    }
}
