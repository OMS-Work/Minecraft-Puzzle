/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
