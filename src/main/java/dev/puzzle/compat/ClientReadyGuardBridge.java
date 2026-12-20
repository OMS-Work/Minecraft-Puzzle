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
