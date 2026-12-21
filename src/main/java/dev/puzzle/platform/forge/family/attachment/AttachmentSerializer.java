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

/** 中性附件序列化契约（重构方案 §3.5 / §4.1，ADR-0007 阶段 E 补齐）。 */
public interface AttachmentSerializer<T> {

    /** Turn the attached instance into a neutral serializable form. */
    Object write(T value);

    /** Restore the attached instance from a neutral serializable form. */
    T read(Object data);
}
