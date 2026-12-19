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
            // Fabric's "class::method" form is a no-argument static hook. Methods with parameters are not supported yet; fail with a clear message instead of passing null.

        }
        throw new NoSuchMethodException(value);
    }
}
