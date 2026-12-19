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
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Some mods register entity types without a matching renderer (usually because their EntityRenderersEvent subscriber failed). */
public final class EntityRendererGuardCompat  {
    public static final EntityRendererGuardCompat INSTANCE = new EntityRendererGuardCompat();

    private EntityRendererGuardCompat() {
    }

    public static boolean appliesTo(String className) {
        if (className.contains("EntityRenderDispatcher")) {
            System.out.println("[Puzzle] erg-check: " + className);
        }
        return className.replace('.', '/').equals("net/minecraft/client/renderer/entity/EntityRenderDispatcher");
    }

    public static byte[] patch(String className, byte[] bytes) {
        return transform(bytes);
    }

    private static byte[] transform(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        int patched = 0;
        for (MethodNode method : node.methods) {
            if (!"shouldRender".equals(method.name)) {
                continue;
            }
            LabelNode present = new LabelNode();
            LabelNode cont = new LabelNode();
            InsnList guard = new InsnList();
            guard.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
            guard.add(new org.objectweb.asm.tree.FieldInsnNode(Opcodes.GETFIELD, node.name,
                    "renderers", "Ljava/util/Map;"));
            guard.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 1));
            guard.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL,
                    "net/minecraft/world/entity/Entity", "getType",
                    "()Lnet/minecraft/world/entity/EntityType;", false));
            guard.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, "java/util/Map", "get",
                    "(Ljava/lang/Object;)Ljava/lang/Object;", true));
            guard.add(new InsnNode(Opcodes.DUP));
            guard.add(new JumpInsnNode(Opcodes.IFNONNULL, present));
            guard.add(new InsnNode(Opcodes.POP));
            guard.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 1));
            guard.add(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.INSTANCEOF,
                    "net/minecraft/world/entity/player/Player"));
            guard.add(new JumpInsnNode(Opcodes.IFNE, cont));
            guard.add(new InsnNode(Opcodes.ICONST_0));
            guard.add(new InsnNode(Opcodes.IRETURN));
            guard.add(present);
            guard.add(new InsnNode(Opcodes.POP));
            guard.add(cont);
            method.instructions.insert(guard);
            patched++;
        }
        if (patched == 0) {
            System.out.println("[Puzzle] erg-debug: shouldRender not found");
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_FRAMES) {
            @Override
            protected String getCommonSuperClass(String type1, String type2) {
                return "java/lang/Object";
            }
        };
        node.accept(writer);
        System.out.println("[Puzzle] compat: missing-renderer guard installed (" + patched + " method(s))");
        return writer.toByteArray();
    }
}
