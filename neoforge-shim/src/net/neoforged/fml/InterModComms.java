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
