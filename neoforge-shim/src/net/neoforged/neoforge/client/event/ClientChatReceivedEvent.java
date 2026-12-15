/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.event;

import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.Event;

/** Client chat message event. */
public class ClientChatReceivedEvent extends Event {

    private final Component message;

    public ClientChatReceivedEvent(Component message) {
        this.message = message;
    }

    public Component getMessage() {
        return message;
    }
}
