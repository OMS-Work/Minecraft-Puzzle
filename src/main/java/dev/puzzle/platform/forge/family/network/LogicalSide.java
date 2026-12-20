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

/**
 * 逻辑侧别（中立描述，不引用任何平台/原版类型）。
 *
 * <p>一条 {@link NetworkDirection} 只能在其目标侧被处理：{@link NetworkDirection#CLIENT_TO_SERVER}
 * 由服务端处理，{@link NetworkDirection#SERVER_TO_CLIENT} 由客户端处理。侧别由 shim 层在接入
 * 真实连接（或跨进程传输）时告诉家族服务；同 JVM loopback 路径不做分侧派发。</p>
 */
public enum LogicalSide {

    /** Dedicated server / integrated server side. */
    SERVER,

    /** Client side. */
    CLIENT
}
