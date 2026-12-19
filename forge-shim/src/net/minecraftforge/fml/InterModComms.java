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
