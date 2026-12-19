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
package net.minecraftforge.client.event;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraftforge.eventbus.api.Event;

/**
 * Forge's client-command registration event.
 *
 * <p>Shape stub: the payload and accessors match Forge 1.21.1 so mods that reference the class can
 * be loaded and subscribed, but Puzzle does not fire it yet — vanilla builds the client-side command
 * dispatcher inside the packet listener, which Puzzle has no clean injection point for. Listeners
 * therefore never run; nothing else about them is affected (BoxLib's client listener class used to
 * abort with {@code NoClassDefFoundError} and now registers normally).</p>
 */
public class RegisterClientCommandsEvent extends Event {

    private final CommandDispatcher<CommandSourceStack> dispatcher;
    private final CommandBuildContext context;

    public RegisterClientCommandsEvent(CommandDispatcher<CommandSourceStack> dispatcher,
                                       CommandBuildContext context) {
        this.dispatcher = dispatcher;
        this.context = context;
    }

    /** {@return the command dispatcher for registering commands to be executed on the client} */
    public CommandDispatcher<CommandSourceStack> getDispatcher() {
        return this.dispatcher;
    }

    /** {@return the context to build the commands for} */
    public CommandBuildContext getBuildContext() {
        return this.context;
    }
}
