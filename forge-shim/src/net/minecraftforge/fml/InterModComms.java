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
package net.minecraftforge.fml;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;

/** In-memory InterModComms queue (messages persist for the lifetime of the process). */
public class InterModComms {

    private static final List<IMCMessage> MESSAGES = new ArrayList<>();

    public static boolean sendTo(String modId, String method, Supplier<?> message) {
        return sendTo("puzzle", modId, method, message);
    }

    public static boolean sendTo(String modId, String method, String senderModId, Supplier<?> message) {
        if (modId == null || method == null || message == null) {
            return false;
        }
        synchronized (MESSAGES) {
            MESSAGES.add(new IMCMessage(senderModId == null ? "puzzle" : senderModId, modId, method, message));
        }
        return true;
    }

    public static Stream<IMCMessage> getMessages(String modId, Predicate<String> methodFilter) {
        synchronized (MESSAGES) {
            return MESSAGES.stream()
                    .filter(message -> message.getModId().equals(modId))
                    .filter(message -> methodFilter == null || methodFilter.test(message.getMethod()))
                    .toList().stream();
        }
    }

    public static Stream<IMCMessage> getMessages(String modId) {
        return getMessages(modId, method -> true);
    }

    public record IMCMessage(String senderModId, String modId, String method, Supplier<?> messageSupplier) {

        public String getSenderModId() {
            return senderModId;
        }

        public String getModId() {
            return modId;
        }

        public String getMethod() {
            return method;
        }

        @SuppressWarnings("unchecked")
        public <T> Supplier<T> getMessageSupplier() {
            return (Supplier<T>) messageSupplier;
        }
    }
}
