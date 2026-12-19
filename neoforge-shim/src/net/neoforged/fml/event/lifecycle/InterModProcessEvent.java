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
