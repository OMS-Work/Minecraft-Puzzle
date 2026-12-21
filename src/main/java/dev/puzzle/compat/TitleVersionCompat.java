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
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Appends the loaded mod count to {@code Minecraft#getVersionType()} for the title screen. */
public final class TitleVersionCompat {

    private static final String TARGET = "net/minecraft/client/Minecraft";
    private static final String MOD_CHECK = "net/minecraft/util/ModCheck";
    private static final String HELPER = "dev/puzzle/compat/TitleVersionCompat";

    private TitleVersionCompat() {
    }

    public static boolean appliesTo(String name) {
        String normalized = name.replace('.', '/');
        return TARGET.equals(normalized) || MOD_CHECK.equals(normalized);
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (MOD_CHECK.equals(name.replace('.', '/'))) {
            return patchModCheck(bytes);
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if (!"getVersionType".equals(method.name) || !"()Ljava/lang/String;".equals(method.desc)) {
                continue;
            }
            for (AbstractInsnNode insn : method.instructions) {
                if (insn instanceof MethodInsnNode call && HELPER.equals(call.owner)
                        && "appendModCount".equals(call.name)) {
                    return bytes;
                }
            }
            for (AbstractInsnNode insn : method.instructions) {
                if (insn.getOpcode() == Opcodes.ARETURN) {
                    method.instructions.insertBefore(insn, new MethodInsnNode(Opcodes.INVOKESTATIC,
                            HELPER, "appendModCount", "(Ljava/lang/String;)Ljava/lang/String;", false));
                    break;
                }
            }
            ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            node.accept(writer);
            System.out.println("[Puzzle] compat: Minecraft.getVersionType mod count");
            return writer.toByteArray();
        }
        return bytes;
    }

    private static byte[] patchModCheck(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if ("shouldReportAsModified".equals(method.name) && "()Z".equals(method.desc)) {
                if (method.instructions.size() == 2
                        && method.instructions.get(0).getOpcode() == Opcodes.ICONST_0
                        && method.instructions.get(1).getOpcode() == Opcodes.IRETURN) {
                    return bytes;
                }
                method.instructions.clear();
                method.instructions.add(new org.objectweb.asm.tree.InsnNode(Opcodes.ICONST_0));
                method.instructions.add(new org.objectweb.asm.tree.InsnNode(Opcodes.IRETURN));
                ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
                node.accept(writer);
                System.out.println("[Puzzle] compat: hide vanilla Modded title suffix");
                return writer.toByteArray();
            }
        }
        return bytes;
    }

    public static String appendModCount(String versionType) {
        if (versionType == null || versionType.isBlank() || versionType.contains("个mod已加载")) {
            return versionType;
        }
        String count = System.getProperty("puzzle.modCount", "").trim();
        if (count.isEmpty() || "0".equals(count)) {
            return versionType;
        }
        return versionType + "-" + count + "个mod已加载";
    }
}