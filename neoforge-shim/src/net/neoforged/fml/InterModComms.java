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
package net.neoforged.fml;

import java.util.function.Supplier;

/** Inter-mod messaging; no-op stub (messages are not delivered under Puzzle). */
public class InterModComms {
    public static boolean sendTo(String modId, String method, Supplier<?> messageSupplier) {
        return false;
    }

    /** Message envelope; Puzzle does not deliver IMC messages but mods reference the type. */
    public static final class IMCMessage {
        private final String sender;
        private final String modId;
        private final String method;
        private final Object message;

        public IMCMessage(String sender, String modId, String method, Object message) {
            this.sender = sender;
            this.modId = modId;
            this.method = method;
            this.message = message;
        }

        public String getSender() {
            return sender;
        }

        public String getModId() {
            return modId;
        }

        public String getMethod() {
            return method;
        }

        public Object getMessageSupplier() {
            return message;
        }

        @Override
        public String toString() {
            return sender + "->" + modId + ":" + method;
        }
    }
}
