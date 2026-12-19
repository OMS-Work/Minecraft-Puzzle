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
