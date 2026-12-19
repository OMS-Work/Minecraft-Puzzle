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
package net.fabricmc.fabric.api.command.v2;

import com.mojang.brigadier.CommandDispatcher;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

/** Fabric API's server command registration hook. */
public interface CommandRegistrationCallback {

    List<CommandRegistrationCallback> LISTENERS = new CopyOnWriteArrayList<>();

    Event<CommandRegistrationCallback> EVENT = new Event<>() {
        @Override
        public CommandRegistrationCallback invoker() {
            return (dispatcher, registryAccess, environment) -> {
                for (CommandRegistrationCallback listener : LISTENERS) {
                    listener.register(dispatcher, registryAccess, environment);
                }
            };
        }

        @Override
        public void register(CommandRegistrationCallback listener) {
            LISTENERS.add(listener);
        }
    };

    void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext registryAccess,
                  Commands.CommandSelection environment);

    /** Fires once the integrated/dedicated server is fully initialized. */
    static void fireFromServer(net.minecraft.server.MinecraftServer server) {
        if (Boolean.getBoolean("puzzle.commands.off")) {
            return;
        }
        if (!FIRED.compareAndSet(false, true)) {
            return;
        }
        try {
            CommandDispatcher<CommandSourceStack> dispatcher = server.getCommands().getDispatcher();
            CommandBuildContext context = CommandBuildContext.simple(
                    server.registryAccess(), server.getWorldData().enabledFeatures());
            Commands.CommandSelection selection = server.isDedicatedServer()
                    ? Commands.CommandSelection.DEDICATED
                    : Commands.CommandSelection.INTEGRATED;
            System.out.println("[Puzzle] firing fabric command registration callbacks ("
                    + LISTENERS.size() + " listener(s), " + selection + ")");
            fire(dispatcher, selection, context);
            try {
                net.neoforged.neoforge.event.CommandEventDriver.fire(dispatcher, context, selection);
            } catch (Throwable failure) {
                System.out.println("[Puzzle] neo command event failed: " + failure);
            }
            try {
                // Forge fires RegisterCommandsEvent on the shared game bus, not the mod buses.
                net.minecraftforge.impl.ForgeEvents.registerCommands(dispatcher, selection, context);
            } catch (Throwable failure) {
                System.out.println("[Puzzle] forge command event failed: " + failure);
            }
        } catch (Throwable failure) {
            System.out.println("[Puzzle] fabric command registration failed: " + failure);
        }
    }

    java.util.concurrent.atomic.AtomicBoolean FIRED = new java.util.concurrent.atomic.AtomicBoolean();

    /** Called from the Commands constructor once the vanilla tree is built. */
    static void fire(CommandDispatcher<CommandSourceStack> dispatcher, Commands.CommandSelection environment,
                     CommandBuildContext registryAccess) {
        for (CommandRegistrationCallback listener : LISTENERS) {
            try {
                listener.register(dispatcher, registryAccess, environment);
            } catch (Throwable failure) {
                System.out.println("[Puzzle] command registration listener failed: "
                        + listener.getClass().getName() + ": " + failure);
            }
        }
        net.fabricmc.fabric.api.command.v1.CommandRegistrationCallback.fire(dispatcher, environment);
    }
}
