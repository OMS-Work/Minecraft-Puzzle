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
