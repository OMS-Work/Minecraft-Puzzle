/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.fml.util;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Reflection helper (name-compatible with NeoForge). */
public final class ObfuscationReflectionHelper {

    private ObfuscationReflectionHelper() {
    }

    /** Thrown when a requested method cannot be found. */
    public static class UnableToFindMethodException extends RuntimeException {
        public UnableToFindMethodException(String message) {
            super(message);
        }

        public UnableToFindMethodException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /** Thrown when a requested field cannot be found. */
    public static class UnableToFindFieldException extends RuntimeException {
        public UnableToFindFieldException(String message) {
            super(message);
        }

        public UnableToFindFieldException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    public static Field findField(Class<?> clazz, String name) {
        Class<?> current = clazz;
        while (current != null) {
            try {
                Field field = current.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            }
        }
        throw new UnableToFindFieldException("Field " + name + " not found in " + clazz);
    }

    @SuppressWarnings("unchecked")
    public static <T> T getPrivateValue(Class<?> clazz, Object instance, String name) {
        try {
            return (T) findField(clazz, name).get(instance);
        } catch (ReflectiveOperationException failure) {
            throw new RuntimeException(failure);
        }
    }

    public static <T, E> void setPrivateValue(Class<? super E> clazz, E instance, T value, String name) {
        setPrivateValue(clazz, instance, name, value);
    }

    public static <T, E> void setPrivateValue(Class<? super E> clazz, E instance, String name, T value) {
        try {
            findField(clazz, name).set(instance, value);
        } catch (ReflectiveOperationException failure) {
            throw new RuntimeException(failure);
        }
    }

    public static Method findMethod(Class<?> clazz, String name, Class<?>... parameters) {
        try {
            Method method = clazz.getDeclaredMethod(name, parameters);
            method.setAccessible(true);
            return method;
        } catch (NoSuchMethodException failure) {
            throw new UnableToFindMethodException("Method " + name + " not found in " + clazz, failure);
        }
    }

    public static <T> Constructor<T> findConstructor(Class<T> clazz, Class<?>... parameters) {
        try {
            Constructor<T> constructor = clazz.getDeclaredConstructor(parameters);
            constructor.setAccessible(true);
            return constructor;
        } catch (NoSuchMethodException failure) {
            throw new RuntimeException(failure);
        }
    }

    public static String remapName(String name) {
        return name;
    }
}
