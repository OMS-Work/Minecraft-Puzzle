/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
