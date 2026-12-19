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
package net.fabricmc.fabric.impl.net;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;

/** Debug helper: {@code -Dpuzzle.autoconnect=host:port} makes the client join that server once it reaches the title screen. Used by Puzzle's own end-to-end tests. */
public final class AutoConnect {

    private static boolean done;
    private static boolean probed;

    static {
        System.out.println("[Puzzle] auto-connect helper loaded");
    }

    private AutoConnect() {
    }

    public static void tick(Minecraft minecraft) {
        ReferenceShot.tick(minecraft);
        if (done) {
            return;
        }
        String target = System.getProperty("puzzle.autoconnect");
        if (!probed) {
            probed = true;
            System.out.println("[Puzzle] auto-connect probe: target=" + target + " screen="
                    + (minecraft.screen == null ? "null" : minecraft.screen.getClass().getSimpleName()));
        }
        if (target == null || minecraft.screen == null) {
            return;
        }
        if (target == null || target.isBlank()) {
            return;
        }
        done = true;
        try {
            ServerAddress address = ServerAddress.parseString(target);
            ServerData data = new ServerData("Puzzle Test", target, ServerData.Type.OTHER);
            System.out.println("[Puzzle] auto-connecting to " + target);
            ConnectScreen.startConnecting(minecraft.screen, minecraft, address, data, false, null);
        } catch (Throwable t) {
            System.out.println("[Puzzle] auto-connect failed: " + t);
        }
    }
}
