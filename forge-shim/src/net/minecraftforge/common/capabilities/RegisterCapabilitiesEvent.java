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
package net.minecraftforge.common.capabilities;

import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.event.lifecycle.ModLifecycleEvent;

import java.util.Collection;

/** Mod-bus lifecycle event for capability registration (Forge 1.21.1 shape; ADR-0003 阶段 E). */
public class RegisterCapabilitiesEvent extends ModLifecycleEvent {

    public RegisterCapabilitiesEvent(ModContainer container) {
        super(container);
    }

    /** Register a capability without a held default instance. */
    public <T> Capability<T> register(Class<T> type, String name, ICapabilityProvider provider) {
        return CapabilityManager.register(type, name, provider);
    }

    /** Register a capability with an optional default instance. */
    public <T> Capability<T> register(Class<T> type, String name, T defaultInstance,
                             ICapabilityProvider provider) {
        return CapabilityManager.register(type, name, defaultInstance, provider);
    }

    /** Immutable snapshot of the capabilities registered so far. */
    public Collection<Capability<?>> registered() {
        return CapabilityManager.registered();
    }
}
