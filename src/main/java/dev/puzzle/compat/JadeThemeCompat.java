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
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Jade's theme helper is cast to a Fabric listener interface that its mixin would add. */
public final class JadeThemeCompat {

    private JadeThemeCompat() {
    }

    public static boolean appliesTo(String name) {
        return name.replace('/', '.').startsWith("snownee.jade.");
    }

    public static byte[] patch(String name, byte[] bytes) {
        String dotted = name.replace('/', '.');
        if (!dotted.startsWith("snownee.jade.")) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        String superName = node.superName == null ? "" : node.superName;
        if (!superName.contains("ReloadListener") && !dotted.endsWith("ThemeHelper")
                && !dotted.endsWith("HarvestToolProvider")) {
            return bytes;
        }
        String iface = "net/fabricmc/fabric/api/resource/IdentifiableResourceReloadListener";
        if (node.interfaces.contains(iface)) {
            return bytes;
        }
        node.interfaces.add(iface);
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "getFabricId",
                "()Lnet/minecraft/resources/ResourceLocation;", null, null);
        String simple = dotted.substring(dotted.lastIndexOf('.') + 1).toLowerCase();
        method.instructions.add(new LdcInsnNode("jade"));
        method.instructions.add(new LdcInsnNode(simple));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                "net/minecraft/resources/ResourceLocation", "fromNamespaceAndPath",
                "(Ljava/lang/String;Ljava/lang/String;)Lnet/minecraft/resources/ResourceLocation;", false));
        method.instructions.add(new InsnNode(Opcodes.ARETURN));
        method.maxStack = 2;
        method.maxLocals = 1;
        node.methods.add(method);
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: ThemeHelper implements Fabric resource listener");
        return writer.toByteArray();
    }
}
