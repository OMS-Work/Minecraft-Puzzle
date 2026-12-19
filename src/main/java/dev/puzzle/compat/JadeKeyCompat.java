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

/** Jade casts {@code InputConstants.Key} to its accessor interface {@code KeyAccess} to attach a display name. */
public final class JadeKeyCompat {

    private JadeKeyCompat() {
    }

    public static boolean appliesTo(String name) {
        return "com.mojang.blaze3d.platform.InputConstants$Key".equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!"com.mojang.blaze3d.platform.InputConstants$Key".equals(name.replace('/', '.'))) {
            return bytes;
        }
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        if (loader == null || loader.getResource("snownee/jade/mixin/KeyAccess.class") == null) {
            return bytes; // Jade is not installed; do not reference its accessor interface
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        String iface = "snownee/jade/mixin/KeyAccess";
        if (node.interfaces.contains(iface)) {
            return bytes;
        }
        node.interfaces.add(iface);
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC,
                "setDisplayName", "(Lnet/minecraft/util/LazyLoadedValue;)V", null, null);
        method.instructions.add(new InsnNode(Opcodes.RETURN));
        method.maxStack = 0;
        method.maxLocals = 2;
        node.methods.add(method);
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: InputConstants$Key implements Jade KeyAccess");
        return writer.toByteArray();
    }
}
