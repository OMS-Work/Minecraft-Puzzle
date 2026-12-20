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

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.List;

/** PlayerAbilityLib's {@code PlayerAbilityView.of}: the bundled library's mixin cannot inject into 1.21.1's {@code ServerPlayer} constructor (1.20.1 signature), so {@code ServerPlayer} never implements… */
public final class PlayerAbilityViewCompat {

    private static final String VIEW = "io.github.ladysnake.pal.impl.PlayerAbilityView";

    private PlayerAbilityViewCompat() {
    }

    public static boolean appliesTo(String className) {
        return VIEW.equals(className);
    }

    public static byte[] patch(String className, byte[] bytes) {
        ClassNode node = new ClassNode();
        new org.objectweb.asm.ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"of".equals(method.name) || !method.desc.endsWith(")L" + VIEW + ";")) {
                continue;
            }
            method.instructions.clear();
            method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                    "dev/puzzle/compat/PlayerAbilityViewCompat", "of",
                    "(Ljava/lang/Object;)Ljava/lang/Object;", false));
            method.instructions.add(new InsnNode(Opcodes.ARETURN));
            method.tryCatchBlocks.clear();
            changed = true;
        }
        if (!changed) {
            return bytes;
        }
        org.objectweb.asm.ClassWriter writer = new org.objectweb.asm.ClassWriter(
                org.objectweb.asm.ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    public static Object of(Object player) {
        try {
            Class<?> view = Class.forName(VIEW, false, player.getClass().getClassLoader());
            if (view.isInstance(player)) {
                return player;
            }
            InvocationHandler handler = (proxy, method, args) -> {
                switch (method.getName()) {
                    case "listPalAbilities":
                        return List.of();
                    case "refreshAllPalAbilities":
                        return null;
                    case "hashCode":
                        return System.identityHashCode(proxy);
                    case "equals":
                        return proxy == (args == null ? null : args[0]);
                    case "toString":
                        return "PuzzleFallbackPlayerAbilityView";
                    default:
                        return null;
                }
            };
            return Proxy.newProxyInstance(view.getClassLoader(), new Class<?>[]{view}, handler);
        } catch (Throwable ignored) {
            return player;
        }
    }
}
