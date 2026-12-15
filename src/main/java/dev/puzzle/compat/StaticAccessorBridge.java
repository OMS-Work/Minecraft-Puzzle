/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.compat;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Reflection bridge used by rewritten static accessor/invoker stubs. */
public final class StaticAccessorBridge {

    private StaticAccessorBridge() {
    }

    public static Object accessor(Class<?> owner, String fieldName) {
        try {
            Field field = owner.getDeclaredField(fieldName);
            field.setAccessible(true);
            return field.get(null);
        } catch (Throwable failure) {
            System.out.println("[Puzzle] static accessor failed: " + owner.getName() + "#" + fieldName
                    + " (" + failure + ")");
            return null;
        }
    }

    public static Object invoke(Class<?> owner, String name, String descriptor, Object[] args) {
        try {
            org.objectweb.asm.Type[] argumentTypes = org.objectweb.asm.Type.getArgumentTypes(descriptor);
            Class<?>[] parameterTypes = argumentTypes.length == 0
                    ? new Class<?>[0]
                    : resolve(owner, argumentTypes);
            if (name.equals("<init>")) {
                Constructor<?> constructor = owner.getDeclaredConstructor(parameterTypes);
                constructor.setAccessible(true);
                return constructor.newInstance(args);
            }
            Method method = owner.getDeclaredMethod(name, parameterTypes);
            method.setAccessible(true);
            return method.invoke(null, args);
        } catch (Throwable failure) {
            System.out.println("[Puzzle] static invoker failed: " + owner.getName() + "#" + name
                    + descriptor + " (" + failure + ")");
            return null;
        }
    }

    private static Class<?>[] resolve(Class<?> owner, org.objectweb.asm.Type[] types) throws Exception {
        Class<?>[] result = new Class<?>[types.length];
        for (int i = 0; i < types.length; i++) {
            result[i] = switch (types[i].getSort()) {
                case org.objectweb.asm.Type.BOOLEAN -> boolean.class;
                case org.objectweb.asm.Type.CHAR -> char.class;
                case org.objectweb.asm.Type.BYTE -> byte.class;
                case org.objectweb.asm.Type.SHORT -> short.class;
                case org.objectweb.asm.Type.INT -> int.class;
                case org.objectweb.asm.Type.FLOAT -> float.class;
                case org.objectweb.asm.Type.LONG -> long.class;
                case org.objectweb.asm.Type.DOUBLE -> double.class;
                default -> Class.forName(types[i].getClassName(), false, owner.getClassLoader());
            };
        }
        return result;
    }
}
