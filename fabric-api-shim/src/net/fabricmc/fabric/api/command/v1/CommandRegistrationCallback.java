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
package net.fabricmc.fabric.api.command.v1;

import com.mojang.brigadier.CommandDispatcher;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

/** Legacy (pre-1.19) Fabric command hook, still used by some mods. */
@Deprecated
public interface CommandRegistrationCallback {

    List<CommandRegistrationCallback> LISTENERS = new CopyOnWriteArrayList<>();

    Event<CommandRegistrationCallback> EVENT = new Event<>() {
        @Override
        public CommandRegistrationCallback invoker() {
            return (dispatcher, dedicated) -> {
                for (CommandRegistrationCallback listener : LISTENERS) {
                    listener.register(dispatcher, dedicated);
                }
            };
        }

        @Override
        public void register(CommandRegistrationCallback listener) {
            LISTENERS.add(listener);
        }
    };

    void register(CommandDispatcher<CommandSourceStack> dispatcher, boolean dedicated);

    static void fire(CommandDispatcher<CommandSourceStack> dispatcher, Commands.CommandSelection environment) {
        boolean dedicated = environment == Commands.CommandSelection.DEDICATED;
        for (CommandRegistrationCallback listener : LISTENERS) {
            try {
                listener.register(dispatcher, dedicated);
            } catch (Throwable failure) {
                System.out.println("[Puzzle] legacy command registration listener failed: "
                        + listener.getClass().getName() + ": " + failure);
            }
        }
    }
}
