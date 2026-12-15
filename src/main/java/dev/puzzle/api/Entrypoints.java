/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.api;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/** Instantiates an entrypoint value: {@code a.b.C} or Fabric's {@code a.b.C::staticMethod}. */
public final class Entrypoints {

    private Entrypoints() {
    }

    public static Object instantiate(String value, ClassLoader loader) throws Exception {
        int separator = value.indexOf("::");
        if (separator <= 0) {
            Class<?> type = Class.forName(value, true, loader);
            java.lang.reflect.Constructor<?> constructor = type.getDeclaredConstructor();
            constructor.setAccessible(true);
            return constructor.newInstance();
        }
        String className = value.substring(0, separator);
        String methodName = value.substring(separator + 2);
        Class<?> type = Class.forName(className, true, loader);
        for (Method method : type.getDeclaredMethods()) {
            if (!method.getName().equals(methodName) || !Modifier.isStatic(method.getModifiers())) {
                continue;
            }
            method.setAccessible(true);
            if (method.getParameterCount() == 0) {
                return method.invoke(null);
            }
            // Fabric's "class::method" form is a no-argument static hook. Methods with parameters
            // are not supported yet; fail with a clear message instead of passing null.

        }
        throw new NoSuchMethodException(value);
    }
}
