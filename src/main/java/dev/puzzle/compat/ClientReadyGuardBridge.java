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

import org.objectweb.asm.Type;

import java.lang.reflect.Method;

/** Invokes a renamed method only when {@code Minecraft.getInstance()} is available. */
public final class ClientReadyGuardBridge {

    private ClientReadyGuardBridge() {
    }

    public static Object invokeIfReady(Object receiver, Class<?> owner, Object[] args, String descriptor,
                                       String originalName) {
        try {
            Class<?> minecraft = Class.forName("net.minecraft.client.Minecraft", false,
                    owner.getClassLoader());
            Object instance = minecraft.getMethod("getInstance").invoke(null);
            if (instance == null) {
                return defaultValue(Type.getReturnType(descriptor));
            }
            Class<?> target = receiver != null ? receiver.getClass() : owner;
            for (Method method : target.getDeclaredMethods()) {
                if (method.getName().equals(originalName) && Type.getMethodDescriptor(method).equals(descriptor)) {
                    method.setAccessible(true);
                    return method.invoke(receiver, args);
                }
            }
            return defaultValue(Type.getReturnType(descriptor));
        } catch (Throwable failure) {
            System.out.println("[Puzzle] client-ready guard skipped " + originalName + ": " + failure);
            return defaultValue(Type.getReturnType(descriptor));
        }
    }

    private static Object defaultValue(Type type) {
        return switch (type.getSort()) {
            case Type.BOOLEAN -> Boolean.FALSE;
            case Type.CHAR -> (char) 0;
            case Type.BYTE -> (byte) 0;
            case Type.SHORT -> (short) 0;
            case Type.INT -> 0;
            case Type.FLOAT -> 0f;
            case Type.LONG -> 0L;
            case Type.DOUBLE -> 0d;
            default -> null;
        };
    }
}
