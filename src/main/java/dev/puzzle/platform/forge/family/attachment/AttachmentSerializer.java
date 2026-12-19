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
package dev.puzzle.platform.forge.family.attachment;

/**
 * 中性附件序列化契约（重构方案 §3.5 / §4.1，ADR-0007 阶段 E 补齐）。
 *
 * <p>family 层不绑定任何 Forge / NeoForge / 原版 NBT 类型：编解码器把附件实例在
 * 运行态对象与<strong>可序列化中性形态</strong>（{@link String} / {@link Number} /
 * {@link Boolean} / {@link java.util.Map} / {@link java.util.List} / {@code byte[]}
 * 等）之间互相转换。存档持久化与网络同步复用同一份契约；具体 NBT 形态由 shim 层适配器
 * （{@code INBTSerializable} / {@code ICapabilitySerializable}）对齐。</p>
 *
 * @param <T> 附件实例类型
 */
public interface AttachmentSerializer<T> {

    /**
     * Turn the attached instance into a neutral serializable form.
     *
     * @param value non-null attached instance
     * @return neutral serializable representation (String / Number / Boolean / Map / List / byte[])
     */
    Object write(T value);

    /**
     * Restore the attached instance from a neutral serializable form.
     *
     * @param data neutral representation previously produced by {@link #write(Object)}
     * @return restored instance
     */
    T read(Object data);
}
