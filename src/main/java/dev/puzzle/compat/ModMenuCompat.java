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
import org.objectweb.asm.tree.MethodNode;

/** Adds the ModMenu config-screen factory method malilib expects when ModMenu is absent. */
public final class ModMenuCompat {

    private static final String TARGET = "fi.dy.masa.malilib.compat.modmenu.ModMenuImpl";

    private ModMenuCompat() {
    }

    public static boolean appliesTo(String name) {
        String d = name.replace('/', '.');
        return TARGET.equals(d) || d.startsWith("fi.dy.masa.");
    }

    public static byte[] patch(String name, byte[] bytes) {
        String dotted = name.replace('/', '.');
        if (!TARGET.equals(dotted) && !dotted.startsWith("fi.dy.masa.")) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if ("getModConfigScreenFactory".equals(method.name)
                    && "()Lnet/neoforged/neoforge/client/gui/IConfigScreenFactory;".equals(method.desc)) {
                return bytes;
            }
        }
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "getModConfigScreenFactory",
                "()Lnet/neoforged/neoforge/client/gui/IConfigScreenFactory;", null, null);
        method.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        method.instructions.add(new InsnNode(Opcodes.ARETURN));
        method.maxStack = 1;
        method.maxLocals = 1;
        node.methods.add(method);
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: ModMenu factory method provided");
        return writer.toByteArray();
    }
}
