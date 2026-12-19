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
