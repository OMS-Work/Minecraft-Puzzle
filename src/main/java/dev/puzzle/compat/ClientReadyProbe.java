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
package dev.puzzle.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Emits a log marker once the client leaves its loading overlay and shows a real screen. */
public final class ClientReadyProbe {
    private ClientReadyProbe() {
    }

    public static void start(ClassLoader loader) {
        Thread thread = new Thread(() -> {
            try {
                Class<?> minecraftClass = Class.forName("net.minecraft.client.Minecraft", false, loader);
                Method getInstance = minecraftClass.getMethod("getInstance");
                Method getOverlay = minecraftClass.getMethod("getOverlay");
                Method execute = minecraftClass.getMethod("execute", Runnable.class);
                Field screenField = null;
                for (Field field : minecraftClass.getDeclaredFields()) {
                    if (field.getType().getName().equals("net.minecraft.client.gui.screens.Screen")) {
                        field.setAccessible(true);
                        screenField = field;
                        break;
                    }
                }
                if (screenField == null) {
                    return;
                }
                Object stableScreen = null;
                int stablePolls = 0;
                for (int i = 0; i < 3600; i++) {
                    Object minecraft = getInstance.invoke(null);
                    if (minecraft != null) {
                        Object screen = screenField.get(minecraft);
                        Object overlay = getOverlay.invoke(minecraft);
                        if (screen != null && overlay == null) {
                            String name = screen.getClass().getSimpleName();
                            boolean loading = name.contains("GenericMessageScreen") || name.contains("ProgressScreen")
                                    || name.contains("Loading") || name.contains("ReceivingLevelScreen");
                            boolean title = false;
                            for (Class<?> type = screen.getClass(); type != null; type = type.getSuperclass()) {
                                if (type.getSimpleName().endsWith("TitleScreen")) {
                                    title = true;
                                    break;
                                }
                            }
                            if (screen == stableScreen) {
                                stablePolls++;
                            } else {
                                stableScreen = screen;
                                stablePolls = 0;
                            }
                            if (!loading && (title || stablePolls >= 20)) {
                                final String screenName = screen.getClass().getName();
                                execute.invoke(minecraft, (Runnable) () ->
                                        System.out.println("[Puzzle] client-ready screen=" + screenName));
                                return;
                            }
                        }
                    }
                    Thread.sleep(250L);
                }
            } catch (Throwable ignored) {
            }
        }, "puzzle-client-ready-probe");
        thread.setDaemon(true);
        thread.start();
    }
}