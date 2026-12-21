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
package net.fabricmc.fabric.api.message.v1;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.network.chat.ChatDecorator;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Server chat decoration event accepted by Architectury. */
public final class ServerMessageDecoratorEvent {

    public static final ResourceLocation CONTENT_PHASE = ResourceLocation.fromNamespaceAndPath("fabric", "content");
    public static final ResourceLocation STYLING_PHASE = ResourceLocation.fromNamespaceAndPath("fabric", "styling");

    public static final Event<ChatDecorator> EVENT = EventFactory.createWithPhases(ChatDecorator.class,
            listeners -> (player, message) -> {
                Component current = message;
                for (ChatDecorator listener : listeners) {
                    current = listener.decorate(player, current);
                }
                return current;
            }, CONTENT_PHASE, STYLING_PHASE, Event.DEFAULT_PHASE);

    private ServerMessageDecoratorEvent() {
    }
}