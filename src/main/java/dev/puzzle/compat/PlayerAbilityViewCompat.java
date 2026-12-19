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
