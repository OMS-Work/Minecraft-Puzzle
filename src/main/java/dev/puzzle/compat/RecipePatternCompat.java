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

/** NeoForge adds ShapedRecipePattern.setCraftingSize; provide it on vanilla. */
public final class RecipePatternCompat {

    private RecipePatternCompat() {
    }

    public static boolean appliesTo(String name) {
        return "net.minecraft.world.item.crafting.ShapedRecipePattern".equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!"net.minecraft.world.item.crafting.ShapedRecipePattern".equals(name.replace('/', '.'))) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if ("setCraftingSize".equals(method.name)) {
                return bytes;
            }
        }
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "setCraftingSize", "(II)V", null, null);
        method.instructions.add(new InsnNode(Opcodes.RETURN));
        method.maxStack = 0;
        method.maxLocals = 2;
        node.methods.add(method);
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: ShapedRecipePattern.setCraftingSize provided");
        return writer.toByteArray();
    }
}
