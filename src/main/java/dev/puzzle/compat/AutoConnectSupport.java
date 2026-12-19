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

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Mixin-free auto-connect used by Puzzle's end-to-end tests. */
public final class AutoConnectSupport {

    private AutoConnectSupport() {
    }

    public static void start(ClassLoader loader, String target) {
        Thread thread = new Thread(() -> {
            try {
                Class<?> minecraftClass = Class.forName("net.minecraft.client.Minecraft", false, loader);
                Method getInstance = minecraftClass.getMethod("getInstance");
                Field screenField = null;
                for (Field field : minecraftClass.getDeclaredFields()) {
                    if (field.getType().getName().equals("net.minecraft.client.gui.screens.Screen")) {
                        field.setAccessible(true);
                        screenField = field;
                        break;
                    }
                }
                if (screenField == null) {
                    System.out.println("[Puzzle] auto-connect: no screen field found");
                    return;
                }
                while (true) {
                    Object minecraft = getInstance.invoke(null);
                    if (minecraft != null) {
                        Object screen = screenField.get(minecraft);
                        if (screen != null) {
                            Object finalMinecraft = minecraft;
                            Object finalScreen = screen;
                            Method execute = minecraftClass.getMethod("execute", Runnable.class);
                            execute.invoke(minecraft, (Runnable) () -> connect(loader, finalMinecraft, finalScreen, target));
                            return;
                        }
                    }
                    Thread.sleep(400L);
                }
            } catch (Throwable failure) {
                System.out.println("[Puzzle] auto-connect failed: " + failure);
            }
        }, "puzzle-auto-connect");
        thread.setDaemon(true);
        thread.start();
    }

    private static void connect(ClassLoader loader, Object minecraft, Object screen, String target) {
        try {
            Class<?> addressClass = Class.forName("net.minecraft.client.multiplayer.resolver.ServerAddress", false, loader);
            Object address = addressClass.getMethod("parseString", String.class).invoke(null, target);
            Class<?> dataClass = Class.forName("net.minecraft.client.multiplayer.ServerData", false, loader);
            Class<?> typeClass = Class.forName("net.minecraft.client.multiplayer.ServerData$Type", false, loader);
            Object other = null;
            for (Object constant : typeClass.getEnumConstants()) {
                if (String.valueOf(constant).equals("OTHER")) {
                    other = constant;
                }
            }
            Object data = null;
            for (Constructor<?> constructor : dataClass.getConstructors()) {
                Class<?>[] parameters = constructor.getParameterTypes();
                if (parameters.length == 3 && parameters[0].equals(String.class)
                        && parameters[1].equals(String.class) && parameters[2].equals(typeClass)) {
                    data = constructor.newInstance("Puzzle Test", target, other);
                    break;
                }
            }
            if (data == null) {
                data = dataClass.getConstructor(String.class, String.class).newInstance("Puzzle Test", target);
            }
            Class<?> connectClass = Class.forName("net.minecraft.client.gui.screens.ConnectScreen", false, loader);
            Method start = null;
            for (Method method : connectClass.getMethods()) {
                if (method.getName().equals("startConnecting") && method.getParameterCount() == 6) {
                    start = method;
                    break;
                }
            }
            if (start == null) {
                System.out.println("[Puzzle] auto-connect: startConnecting not found");
                return;
            }
            System.out.println("[Puzzle] auto-connecting to " + target);
            start.invoke(null, screen, minecraft, address, data, false, null);
        } catch (Throwable failure) {
            System.out.println("[Puzzle] auto-connect failed: " + failure);
        }
    }


    /** Mixin-free reference screenshot: waits for the title screen (no Mojang/onboarding overlay), swaps in the deterministic ReferenceScreen, then captures the game window to {@code path}. */
    public static void startReference(ClassLoader loader, String path, int ticks) {
        Thread thread = new Thread(() -> {
            try {
                Class<?> minecraftClass = Class.forName("net.minecraft.client.Minecraft", false, loader);
                Method getInstance = minecraftClass.getMethod("getInstance");
                Method getOverlay = minecraftClass.getMethod("getOverlay");
                Field screenField = null;
                for (Field field : minecraftClass.getDeclaredFields()) {
                    if (field.getType().getName().equals("net.minecraft.client.gui.screens.Screen")) {
                        field.setAccessible(true);
                        screenField = field;
                        break;
                    }
                }
                if (screenField == null) {
                    System.out.println("[Puzzle] reference screenshot: no screen field");
                    return;
                }
                Object ready = null;
                for (int i = 0; i < 2400; i++) {
                    Object minecraft = getInstance.invoke(null);
                    if (minecraft != null) {
                        Object screen = screenField.get(minecraft);
                        Object overlay = getOverlay.invoke(minecraft);
                        if (screen != null && overlay == null
                                && screen.getClass().getSimpleName().equals("TitleScreen")) {
                            System.out.println("[Puzzle] reference trigger: screen="
                                    + screen.getClass().getName());
                            if (overlay != null) {
                                try {
                                    minecraftClass.getMethod("setOverlay",
                                            Class.forName("net.minecraft.client.gui.screens.Overlay", false, loader))
                                            .invoke(minecraft, (Object) null);
                                } catch (Throwable ignored) {
                                }
                            }
                            ready = minecraft;
                            break;
                        }
                    }
                    Thread.sleep(250L);
                }
                if (ready == null) {
                    System.out.println("[Puzzle] reference screenshot: client not ready");
                    return;
                }
                final Object minecraft = ready;
                final Field screen = screenField;
                minecraftClass.getMethod("execute", Runnable.class).invoke(minecraft, new Runnable() {
                    @Override
                    public void run() {
                        try {
                            final Object reference = Class.forName(
                                    "net.fabricmc.fabric.impl.net.ReferenceScreen", true, loader)
                                    .getConstructor().newInstance();
                            final java.lang.reflect.Method setScreen = minecraftClass.getMethod("setScreen",
                                    Class.forName("net.minecraft.client.gui.screens.Screen", false, loader));
                            setScreen.invoke(minecraft, reference);
                            try {
                                Object options = minecraftClass.getField("options").get(minecraft);
                                options.getClass().getField("hideGui").setBoolean(options, true);
                            } catch (Throwable ignored) {
                            }
                            Thread driver = new Thread(() -> {
                                try {
                                    for (int i = 0; i < Math.max(1, ticks); i++) {
                                        Thread.sleep(50L);
                                        if (screen.get(minecraft) != reference) {
                                            setScreen.invoke(minecraft, reference);
                                        }
                                    }
                                    minecraftClass.getMethod("execute", Runnable.class).invoke(minecraft,
                                            new Runnable() {
                                                @Override
                                                public void run() {
                                                    grab(loader, minecraft, minecraftClass, path);
                                                }
                                            });
                                } catch (Throwable failure) {
                                    System.out.println("[Puzzle] reference screenshot failed: " + failure);
                                }
                            }, "puzzle-reference-shot-driver");
                            driver.setDaemon(true);
                            driver.start();
                        } catch (Throwable failure) {
                            System.out.println("[Puzzle] reference screenshot failed: " + failure);
                        }
                    }
                });
            } catch (Throwable failure) {
                System.out.println("[Puzzle] reference screenshot failed: " + failure);
            }
        }, "puzzle-reference-shot");
        thread.setDaemon(true);
        thread.start();
    }

    private static void grab(ClassLoader loader, Object minecraft, Class<?> minecraftClass, String path) {
        try {
            Object target = minecraftClass.getMethod("getMainRenderTarget").invoke(minecraft);
            Class<?> screenshot = Class.forName("net.minecraft.client.Screenshot", true, loader);
            java.io.File file = new java.io.File(path).getAbsoluteFile();
            java.io.File directory = file.getParentFile();
            if (directory != null && "screenshots".equals(directory.getName())) {
                directory = directory.getParentFile();
            }
            final java.io.File outDir = directory;
            java.util.function.Consumer<Object> consumer = message ->
                    System.out.println("[Puzzle] reference screenshot: " + message);
            for (Method method : screenshot.getMethods()) {
                if (method.getName().equals("grab") && method.getParameterCount() == 4) {
                    method.invoke(null, outDir, file.getName(), target, consumer);
                    break;
                }
            }
            System.out.println("[Puzzle] reference screenshot written: " + outDir + "/screenshots/" + file.getName());
        } catch (Throwable failure) {
            System.out.println("[Puzzle] reference screenshot failed: " + failure);
        }
    }
}
