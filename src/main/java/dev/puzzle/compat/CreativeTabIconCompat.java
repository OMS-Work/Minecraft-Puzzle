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
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TryCatchBlockNode;

/** Keeps a creative tab whose icon entry was never registered from crashing the creative screen. */
public final class CreativeTabIconCompat {

    private static final String TAB = "net/minecraft/world/item/CreativeModeTab";
    private static final String STACK = "net/minecraft/world/item/ItemStack";
    private static final String ICON_DESC = "()L" + STACK + ";";

    private CreativeTabIconCompat() {
    }

    public static boolean appliesTo(String name) {
        return TAB.equals(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"getIconItem".equals(method.name) || !ICON_DESC.equals(method.desc)) {
                continue;
            }
            LabelNode start = new LabelNode();
            LabelNode end = new LabelNode();
            LabelNode handler = new LabelNode();
            method.instructions.insert(start);
            method.instructions.add(end);
            method.instructions.add(handler);
            method.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, STACK, "EMPTY",
                    "L" + STACK + ";"));
            method.instructions.add(new InsnNode(Opcodes.ARETURN));
            method.tryCatchBlocks.add(
                    new TryCatchBlockNode(start, end, handler, "java/lang/Throwable"));
            changed = true;
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_FRAMES) {
            @Override
            protected String getCommonSuperClass(String type1, String type2) {
                return "java/lang/Object";
            }
        };
        node.accept(writer);
        return writer.toByteArray();
    }
}
