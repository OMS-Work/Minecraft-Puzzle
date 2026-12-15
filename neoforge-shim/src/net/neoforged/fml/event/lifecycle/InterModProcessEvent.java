/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.fml.event.lifecycle;

/** Minimal inter-mod communication event. */
public class InterModProcessEvent extends net.neoforged.bus.api.Event implements net.neoforged.fml.event.IModBusEvent {

    public void enqueueWork(Runnable work) {
        work.run();
    }

    public java.util.stream.Stream<net.neoforged.fml.InterModComms.IMCMessage> getIMCStream() {
        return java.util.stream.Stream.empty();
    }

    public java.util.stream.Stream<net.neoforged.fml.InterModComms.IMCMessage> getIMCStream(
            java.util.function.Predicate<String> modFilter) {
        return java.util.stream.Stream.empty();
    }
}
