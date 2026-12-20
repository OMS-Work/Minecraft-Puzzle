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
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Mod-initialisation trigger without Mixin: call {@code ModBootstrap.runIfPending()} at the head of {@code BuiltInRegistries.bootStrap()}, the same point the internal mixin targets. */
public final class RegistryBootstrapCompat {

    private RegistryBootstrapCompat() {
    }

    public static boolean appliesTo(String name) {
        return "net.minecraft.core.registries.BuiltInRegistries".equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        RegistryBootstrapBridge.setGameLoader(loader);
        if (!"net.minecraft.core.registries.BuiltInRegistries".equals(name.replace('/', '.'))) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"bootStrap".equals(method.name) || !"()V".equals(method.desc)) {
                continue;
            }
            // Head: materialise NeoForge enum extensions before vanilla's registrations initialise the structure/biome codecs that capture MobCategory.CODEC / Rarity.
            method.instructions.insert(new MethodInsnNode(Opcodes.INVOKESTATIC,
                    "dev/puzzle/compat/RegistryBootstrapBridge", "onBootStrapStart", "()V", false));
            for (org.objectweb.asm.tree.AbstractInsnNode insn : method.instructions.toArray()) {
                if (insn.getOpcode() == Opcodes.RETURN) {
                    method.instructions.insertBefore(insn, new MethodInsnNode(Opcodes.INVOKESTATIC,
                            "dev/puzzle/compat/RegistryBootstrapBridge", "onBootStrapEnd", "()V", false));
                }
            }
            changed = true;
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: injected mod-init trigger into BuiltInRegistries.bootStrap");
        return writer.toByteArray();
    }
}
