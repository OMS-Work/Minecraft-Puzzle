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
package net.neoforged.neoforge.event;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;

/** Fires RegisterCommandsEvent on every mod bus (NeoForge mods register commands this way). */
public final class CommandEventDriver {

    private static boolean fired;

    private CommandEventDriver() {
    }

    public static synchronized void fire(CommandDispatcher<CommandSourceStack> dispatcher,
                                         CommandBuildContext buildContext,
                                         Commands.CommandSelection selection) {
        if (fired || dispatcher == null) {
            return;
        }
        fired = true;
        RegisterCommandsEvent event = new RegisterCommandsEvent(dispatcher, buildContext, selection);
        int delivered = 0;
        for (ModContainer container : ModList.get().getMods()) {
            IEventBus bus = container.getEventBus();
            if (bus == null) {
                continue;
            }
            try {
                bus.post(event);
                delivered++;
            } catch (Throwable failure) {
                System.out.println("[Puzzle] command event listener failed: "
                        + container.getModId() + ": " + failure);
            }
        }
        System.out.println("[Puzzle] register commands event delivered to " + delivered + " mod bus(es)");
    }
}
