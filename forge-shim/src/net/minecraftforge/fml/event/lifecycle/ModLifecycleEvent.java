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
package net.minecraftforge.fml.event.lifecycle;

import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.event.IModBusEvent;

/** Base class of Forge mod lifecycle events. */
public class ModLifecycleEvent extends Event implements IModBusEvent {

    private final ModContainer container;

    public ModLifecycleEvent(ModContainer container) {
        this.container = container;
    }

    public final String description() {
        String name = getClass().getSimpleName();
        return name + ": " + (container == null ? "?" : container.getModId());
    }

    public java.util.stream.Stream<Object> getIMCStream() {
        return java.util.stream.Stream.empty();
    }

    public java.util.stream.Stream<Object> getIMCStream(java.util.function.Predicate<String> modId) {
        return java.util.stream.Stream.empty();
    }

    ModContainer getContainer() {
        return container;
    }

    @Override
    public String toString() {
        return description();
    }
}
