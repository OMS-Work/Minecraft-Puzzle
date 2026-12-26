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

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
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
                if (owner.isEnum()) {
                    MethodHandle constructor = MethodHandles.privateLookupIn(owner, MethodHandles.lookup())
                            .findConstructor(owner, MethodType.methodType(void.class, parameterTypes));
                    return constructor.invokeWithArguments(args);
                }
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
