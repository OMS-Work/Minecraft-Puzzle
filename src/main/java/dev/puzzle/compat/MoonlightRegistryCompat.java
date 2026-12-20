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

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Moonlight's MapRegistry throws on duplicate keys; tolerate them by returning the existing value. */
public final class MoonlightRegistryCompat {

    private static final String TARGET = "net.mehvahdjukaar.moonlight.api.misc.MapRegistry";

    private MoonlightRegistryCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!TARGET.equals(name.replace('/', '.'))) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        MethodNode original = null;
        for (MethodNode method : node.methods) {
            if ("register".equals(method.name) && method.desc.startsWith("(Lnet/minecraft/resources/ResourceLocation;")
                    && method.desc.endsWith(")Ljava/lang/Object;")) {
                original = method;
                break;
            }
        }
        if (original == null || original.name.startsWith("puzzle$original$")) {
            return bytes;
        }
        String descriptor = original.desc;
        original.name = "puzzle$original$register";
        MethodNode replacement = new MethodNode(original.access, "register", descriptor, null, null);
        replacement.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        replacement.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        replacement.instructions.add(new VarInsnNode(Opcodes.ALOAD, 2));
        replacement.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                "dev/puzzle/compat/MoonlightMapRegistryBridge", "register",
                "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", false));
        replacement.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, "java/lang/Object"));
        replacement.instructions.add(new InsnNode(Opcodes.ARETURN));
        node.methods.add(replacement);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: Moonlight MapRegistry tolerates duplicates");
        return writer.toByteArray();
    }
}
