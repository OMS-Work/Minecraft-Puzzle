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
import org.objectweb.asm.tree.VarInsnNode;

/** NeoForge adds static {@code create(ResourceLocation)} factories to the tag helper classes. */
public final class TagFactoryCompat {

    private TagFactoryCompat() {
    }

    public static boolean appliesTo(String name) {
        String d = name.replace('/', '.');
        return "net.minecraft.tags.ItemTags".equals(d) || "net.minecraft.tags.BlockTags".equals(d);
    }

    public static byte[] patch(String name, byte[] bytes) {
        String dotted = name.replace('/', '.');
        String registry;
        if ("net.minecraft.tags.ItemTags".equals(dotted)) {
            registry = "net/minecraft/core/registries/Registries$ITEM";
        } else if ("net.minecraft.tags.BlockTags".equals(dotted)) {
            registry = "net/minecraft/core/registries/Registries$BLOCK";
        } else {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if ("create".equals(method.name)
                    && method.desc.equals("(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/tags/TagKey;")) {
                return bytes;
            }
        }
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "create",
                "(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/tags/TagKey;", null, null);
        method.instructions.add(new org.objectweb.asm.tree.FieldInsnNode(Opcodes.GETSTATIC,
                "net/minecraft/core/registries/Registries", registry.split("\\$")[1],
                "Lnet/minecraft/resources/ResourceKey;"));
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "net/minecraft/tags/TagKey",
                "create", "(Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/tags/TagKey;",
                false));
        method.instructions.add(new InsnNode(Opcodes.ARETURN));
        method.maxStack = 2;
        method.maxLocals = 1;
        node.methods.add(method);
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: " + dotted + ".create() provided");
        return writer.toByteArray();
    }
}
