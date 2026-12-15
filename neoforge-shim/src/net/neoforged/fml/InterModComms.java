/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
