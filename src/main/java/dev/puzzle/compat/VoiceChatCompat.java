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
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** VoiceChat's mixin adds a duck interface to PackRepository; when that mixin cannot apply we add the same interface and its single method directly (only when the mod is present on the classpath). */
public final class VoiceChatCompat {

    private static final String INTERFACE = "de/maxhenkel/voicechat/resourcepacks/IPackRepository";

    private VoiceChatCompat() {
    }

    public static boolean appliesTo(String name) {
        return "net.minecraft.server.packs.repository.PackRepository".equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        if (!"net.minecraft.server.packs.repository.PackRepository".equals(name.replace('/', '.'))) {
            return bytes;
        }
        if (loader.getResource(INTERFACE + ".class") == null) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        if (!node.interfaces.contains(INTERFACE)) {
            node.interfaces.add(INTERFACE);
        }
        for (MethodNode method : node.methods) {
            if ("voicechat$addSource".equals(method.name)) {
                return bytes;
            }
        }
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "voicechat$addSource",
                "(Lnet/minecraft/server/packs/repository/RepositorySource;)V", null, null);
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                "dev/puzzle/compat/VoiceChatBridge", "addSource",
                "(Ljava/lang/Object;Ljava/lang/Object;)V", false));
        method.instructions.add(new InsnNode(Opcodes.RETURN));
        method.maxStack = 3;
        method.maxLocals = 2;
        node.methods.add(method);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: PackRepository implements voicechat IPackRepository");
        return writer.toByteArray();
    }
}
