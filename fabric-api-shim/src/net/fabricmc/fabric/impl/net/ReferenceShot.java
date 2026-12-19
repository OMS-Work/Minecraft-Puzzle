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
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;

import java.io.File;

/** Debug capture for Reference Image testing: replaces the title screen with a deterministic {@link ReferenceScreen}, waits a few ticks, then writes a screenshot to {@code -Dpuzzle.referenceScreenshot}. */
public final class ReferenceShot {

    private static int ticks;
    private static boolean screenSet;
    private static boolean done;

    private ReferenceShot() {
    }

    public static void tick(Minecraft minecraft) {
        String path = System.getProperty("puzzle.referenceScreenshot");
        if (path == null || path.isBlank() || done) {
            return;
        }
        if (!screenSet) {
            // The Mojang logo overlay would be composited over the reference screen.
            if (minecraft.getOverlay() != null) {
                return;
            }
            if (minecraft.screen instanceof TitleScreen) {
                minecraft.setScreen(new ReferenceScreen());
                minecraft.options.hideGui = true;
                screenSet = true;
            }
            return;
        }
        int wait = Integer.getInteger("puzzle.referenceTicks", 40);
        if (++ticks < wait) {
            return;
        }
        done = true;
        File file = new File(path).getAbsoluteFile();
        File directory = file.getParentFile();
        // Screenshot.grab() itself appends "screenshots/"; avoid a double nested directory.
        if (directory != null && "screenshots".equals(directory.getName())) {
            directory = directory.getParentFile();
        }
        Screenshot.grab(directory, file.getName(), minecraft.getMainRenderTarget(), component -> {
        });
        System.out.println("[Puzzle] reference screenshot written: " + file);
    }
}
