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
package net.neoforged.neoforge.client.event;

import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;

/** Client model events. */
public class ModelEvent extends Event implements IModBusEvent {

    public static class RegisterAdditional extends ModelEvent {
        public void register(ModelResourceLocation modelLocation) {
            ClientRegistrationDriver.registerAdditionalModel(modelLocation);
        }
    }

    public static class ModifyBakingResult extends ModelEvent {
    }

    public static class BakingCompleted extends ModelEvent {
    }

    public static class RegisterGeometryLoaders extends ModelEvent {
        public void register(ResourceLocation name, IGeometryLoader loader) {
            ClientRegistrationDriver.registerGeometryLoader(name, loader);
        }
    }
}
