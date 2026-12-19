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
