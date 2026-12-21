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
package net.fabricmc.fabric.api.client.screen.v1;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Fabric screen lifecycle events. */
public final class ScreenEvents {

    @FunctionalInterface
    public interface BeforeInit {
        void beforeInit(Minecraft client, Screen screen, int scaledWidth, int scaledHeight);
    }

    @FunctionalInterface
    public interface AfterInit {
        void afterInit(Minecraft client, Screen screen, int scaledWidth, int scaledHeight);
    }

    @FunctionalInterface
    public interface Remove {
        void onRemove(Screen screen);
    }

    @FunctionalInterface
    public interface BeforeRender {
        void beforeRender(Screen screen, net.minecraft.client.gui.GuiGraphics guiGraphics, int mouseX, int mouseY,
                          float tickDelta);
    }

    @FunctionalInterface
    public interface AfterRender {
        void afterRender(Screen screen, net.minecraft.client.gui.GuiGraphics guiGraphics, int mouseX, int mouseY,
                         float tickDelta);
    }

    @FunctionalInterface
    public interface BeforeTick {
        void beforeTick(Screen screen);
    }

    @FunctionalInterface
    public interface AfterTick {
        void afterTick(Screen screen);
    }

    public static final Event<BeforeInit> BEFORE_INIT = EventFactory.createArrayBacked(BeforeInit.class, listeners ->
            (client, screen, width, height) -> {
                for (BeforeInit listener : listeners) {
                    listener.beforeInit(client, screen, width, height);
                }
            });

    public static final Event<AfterInit> AFTER_INIT = EventFactory.createArrayBacked(AfterInit.class, listeners ->
            (client, screen, width, height) -> {
                for (AfterInit listener : listeners) {
                    listener.afterInit(client, screen, width, height);
                }
            });

    public static Event<Remove> remove(Screen screen) {
        return EventFactory.createArrayBacked(Remove.class, listeners -> screen0 -> {
            for (Remove listener : listeners) {
                listener.onRemove(screen0);
            }
        });
    }

    public static Event<BeforeRender> beforeRender(Screen screen) {
        return EventFactory.createArrayBacked(BeforeRender.class, listeners ->
                (screen0, graphics, mouseX, mouseY, delta) -> {
                    for (BeforeRender listener : listeners) {
                        listener.beforeRender(screen0, graphics, mouseX, mouseY, delta);
                    }
                });
    }

    public static Event<AfterRender> afterRender(Screen screen) {
        return EventFactory.createArrayBacked(AfterRender.class, listeners ->
                (screen0, graphics, mouseX, mouseY, delta) -> {
                    for (AfterRender listener : listeners) {
                        listener.afterRender(screen0, graphics, mouseX, mouseY, delta);
                    }
                });
    }

    public static Event<BeforeTick> beforeTick(Screen screen) {
        return EventFactory.createArrayBacked(BeforeTick.class, listeners -> screen0 -> {
            for (BeforeTick listener : listeners) {
                listener.beforeTick(screen0);
            }
        });
    }

    public static Event<AfterTick> afterTick(Screen screen) {
        return EventFactory.createArrayBacked(AfterTick.class, listeners -> screen0 -> {
            for (AfterTick listener : listeners) {
                listener.afterTick(screen0);
            }
        });
    }

    private ScreenEvents() {
    }
}