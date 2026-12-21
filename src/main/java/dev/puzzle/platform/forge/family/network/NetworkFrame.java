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

/** 跨传输帧（中性字节信封，不引用平台/原版类型）。 */
public record NetworkFrame(int messageId, NetworkDirection direction, byte[] payload) {

    public NetworkFrame {
        if (messageId < 0 || messageId > 255) {
            throw new IllegalArgumentException("message id must be in 0..255: " + messageId);
        }
        if (direction == null) {
            throw new IllegalArgumentException("direction must not be null");
        }
        if (payload == null) {
            throw new IllegalArgumentException("payload must not be null");
        }
    }
}
