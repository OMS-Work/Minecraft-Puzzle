/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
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

/** Fabric's custom-ingredient registry rejects duplicate identifiers; tolerate by replacing. */
public final class RecipeSerializerCompat {

    private RecipeSerializerCompat() {
    }

    public static boolean appliesTo(String name) {
        return "net.fabricmc.fabric.impl.recipe.ingredient.CustomIngredientImpl".equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!"net.fabricmc.fabric.impl.recipe.ingredient.CustomIngredientImpl".equals(name.replace('/', '.'))) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"registerSerializer".equals(method.name)
                    || !method.desc.equals("(Lnet/fabricmc/fabric/api/recipe/v1/ingredient/CustomIngredientSerializer;)V")) {
                continue;
            }
            method.instructions.clear();
            method.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC,
                    "net/fabricmc/fabric/impl/recipe/ingredient/CustomIngredientImpl", "REGISTERED_SERIALIZERS",
                    "Ljava/util/Map;"));
            method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            method.instructions.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE,
                    "net/fabricmc/fabric/api/recipe/v1/ingredient/CustomIngredientSerializer", "getIdentifier",
                    "()Lnet/minecraft/resources/ResourceLocation;", true));
            method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            method.instructions.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, "java/util/Map", "put",
                    "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true));
            method.instructions.add(new InsnNode(Opcodes.POP));
            method.instructions.add(new InsnNode(Opcodes.RETURN));
            method.tryCatchBlocks.clear();
            method.localVariables = null;
            changed = true;
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: duplicate recipe serializers tolerated");
        return writer.toByteArray();
    }
}
