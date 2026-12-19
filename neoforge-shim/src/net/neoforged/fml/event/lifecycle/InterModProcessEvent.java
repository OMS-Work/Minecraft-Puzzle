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
