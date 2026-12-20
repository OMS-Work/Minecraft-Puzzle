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
