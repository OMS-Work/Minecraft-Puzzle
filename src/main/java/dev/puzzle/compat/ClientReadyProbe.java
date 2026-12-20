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
package dev.puzzle.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import sun.misc.Unsafe;

/** Emits a log marker once the client leaves its loading overlay and shows a real screen. */
public final class ClientReadyProbe {
    private ClientReadyProbe() {
    }

    public static void start(ClassLoader loader) {
        Thread thread = new Thread(() -> {
            try {
                Class<?> minecraftClass = Class.forName("net.minecraft.client.Minecraft", false, loader);
                Field unsafeField = Unsafe.class.getDeclaredField("theUnsafe");
                unsafeField.setAccessible(true);
                Unsafe unsafe = (Unsafe) unsafeField.get(null);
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
                    if (unsafe.shouldBeInitialized(minecraftClass)) {
                        Thread.sleep(250L);
                        continue;
                    }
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