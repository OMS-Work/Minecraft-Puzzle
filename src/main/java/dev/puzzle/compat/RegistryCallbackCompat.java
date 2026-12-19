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

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/** Adds NeoForge's {@code Registry.addCallback} default method to the vanilla interface and keeps the callbacks alive so newly registered entries can be announced. */
public final class RegistryCallbackCompat {

    private static final String TARGET = "net.minecraft.core.Registry";
    private static final String DESC = "(Lnet/neoforged/neoforge/registries/callback/RegistryCallback;)V";

    private static final Map<Object, List<Object>> CALLBACKS = new ConcurrentHashMap<>();

    private RegistryCallbackCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if (method.name.equals("addCallback") && method.desc.equals(DESC)) {
                return bytes;
            }
        }
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "addCallback", DESC, null, null);
        method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
        method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 1));
        method.instructions.add(new org.objectweb.asm.tree.MethodInsnNode(Opcodes.INVOKESTATIC,
                "dev/puzzle/compat/RegistryCallbackCompat", "callback",
                "(Ljava/lang/Object;Ljava/lang/Object;)V", false));
        method.instructions.add(new org.objectweb.asm.tree.InsnNode(Opcodes.RETURN));
        method.maxStack = 2;
        method.maxLocals = 2;
        node.methods.add(method);
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }

    /** Called from the patched {@code Registry.addCallback}. */
    public static void callback(Object registry, Object callback) {
        if (registry != null && callback != null) {
            CALLBACKS.computeIfAbsent(registry, key -> new CopyOnWriteArrayList<>()).add(callback);
        }
    }

    /** Announces an entry to every callback registered for that registry. */
    public static void notifyAdd(Object registry, Object value) {
        if (registry == null || value == null) {
            return;
        }
        List<Object> callbacks = CALLBACKS.get(registry);
        if (callbacks == null || callbacks.isEmpty()) {
            return;
        }
        try {
            Object optional = registry.getClass().getMethod("getResourceKey", Object.class)
                    .invoke(registry, value);
            Object key = ((java.util.Optional<?>) optional).orElse(null);
            if (key == null) {
                return;
            }
            int id = (Integer) registry.getClass().getMethod("getId", Object.class).invoke(registry, value);
            for (Object callback : callbacks) {
                try {
                    Method onAdd = null;
                    for (Method candidate : callback.getClass().getMethods()) {
                        if (!candidate.getName().equals("onAdd") || candidate.getParameterCount() != 4) {
                            continue;
                        }
                        onAdd = candidate;
                        break;
                    }
                    if (onAdd == null) {
                        continue;
                    }
                    onAdd.setAccessible(true);
                    Class<?> registryType = onAdd.getParameterTypes()[0];
                    Object typedRegistry = registryType.isInstance(registry) ? registry : registry;
                    onAdd.invoke(callback, typedRegistry, id, key, value);
                } catch (Throwable failure) {
                    System.out.println("[Puzzle] registry callback failed: " + failure);
                }
            }
        } catch (Throwable failure) {
            System.out.println("[Puzzle] could not announce registry entry: " + failure);
        }
    }
}
