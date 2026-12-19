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
