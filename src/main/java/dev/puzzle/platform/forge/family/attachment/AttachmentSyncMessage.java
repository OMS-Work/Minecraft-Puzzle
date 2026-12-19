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
package dev.puzzle.platform.forge.family.attachment;

/**
 * 附件数据同步消息（阶段 E 补齐；同 JVM loopback 往返）。
 *
 * <p>消息携带目标 owner 的中性标识、附件键与中性序列化形态；接收端把载荷还原到
 * {@link AttachmentService}。载荷以 {@link String} 传输，具体类型由附件序列化契约
 * （{@link AttachmentSerializer}）在应用侧解码。</p>
 *
 * <p><b>诚实限制</b>：当前派发只走同 JVM loopback 队列，不建立真实跨进程 socket；
 * 真实跨端连接与分侧派发属后续阶段（并行 WS-F2 负责），本类型不依赖网络包内部实现。</p>
 *
 * @param ownerRef 目标 owner 的中性标识（{@link AttachmentSyncService#registerOwner(Object)} 分配）
 * @param key      附件命名标识（约定 {@code modid:capability}）
 * @param payload  中性序列化形态（字符串传输）
 */
public record AttachmentSyncMessage(String ownerRef, String key, String payload) {

    public AttachmentSyncMessage {
        if (ownerRef == null || ownerRef.isBlank()) {
            throw new IllegalArgumentException("ownerRef must not be blank");
        }
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("key must not be blank");
        }
        payload = payload == null ? "" : payload;
    }
}
