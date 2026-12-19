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
package dev.puzzle.api;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/** Instantiates an entrypoint value: {@code a.b.C} or Fabric's {@code a.b.C::staticMethod}. */
public final class Entrypoints {

    private Entrypoints() {
    }

    public static Object instantiate(String value, ClassLoader loader, Object modContainer, String adapter)
            throws Exception {
        if (adapter == null || adapter.isBlank() || "default".equals(adapter)) {
            return instantiate(value, loader);
        }
        net.fabricmc.loader.api.ModContainer container = modContainer instanceof net.fabricmc.loader.api.ModContainer c
                ? c : null;
        return dev.puzzle.adapter.fabric.LanguageAdapters.create(adapter, container, value, loader);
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
            // Fabric's "class::method" form is a no-argument static hook. Methods with parameters are not supported yet; fail with a clear message instead of passing null.

        }
        throw new NoSuchMethodException(value);
    }
}
