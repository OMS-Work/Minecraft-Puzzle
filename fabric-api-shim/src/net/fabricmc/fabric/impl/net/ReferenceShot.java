/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.fabric.impl.net;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;

import java.io.File;

/**
 * Debug capture for Reference Image testing: replaces the title screen with a deterministic
 * {@link ReferenceScreen}, waits a few ticks, then writes a screenshot to
 * {@code -Dpuzzle.referenceScreenshot}.
 */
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
