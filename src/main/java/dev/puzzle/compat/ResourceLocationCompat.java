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
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Restores the pre-1.21 {@code new ResourceLocation(String)} / {@code new ResourceLocation(namespace, path)} constructors that were replaced by the static factories {@code ResourceLocation.parse} and… */
public final class ResourceLocationCompat {

    private static final String OWNER = "net/minecraft/resources/ResourceLocation";
    private static final String STRING = "Ljava/lang/String;";
    private static final String SELF = "Lnet/minecraft/resources/ResourceLocation;";

    private ResourceLocationCompat() {
    }

    public static boolean appliesTo(String name) {
        return "net.minecraft.resources.ResourceLocation".equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean one = false;
        boolean two = false;
        for (MethodNode method : node.methods) {
            if ("<init>".equals(method.name) && ("(" + STRING + ")V").equals(method.desc)) {
                one = true;
            }
            if ("<init>".equals(method.name) && ("(" + STRING + STRING + ")V").equals(method.desc)) {
                two = true;
            }
        }
        if (one && two) {
            return bytes;
        }
        if (!one) {
            node.methods.add(oneArg());
        }
        if (!two) {
            node.methods.add(twoArg());
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: ResourceLocation legacy constructors restored");
        return writer.toByteArray();
    }

    private static MethodNode oneArg() {
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "(" + STRING + ")V", null, null);
        InsnList code = method.instructions;
        code.add(new VarInsnNode(Opcodes.ALOAD, 0));
        code.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false));
        code.add(new VarInsnNode(Opcodes.ALOAD, 1));
        code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, OWNER, "parse", "(" + STRING + ")" + SELF, false));
        code.add(new VarInsnNode(Opcodes.ASTORE, 2));
        code.add(new VarInsnNode(Opcodes.ALOAD, 0));
        code.add(new VarInsnNode(Opcodes.ALOAD, 2));
        code.add(new FieldInsnNode(Opcodes.GETFIELD, OWNER, "namespace", STRING));
        code.add(new FieldInsnNode(Opcodes.PUTFIELD, OWNER, "namespace", STRING));
        code.add(new VarInsnNode(Opcodes.ALOAD, 0));
        code.add(new VarInsnNode(Opcodes.ALOAD, 2));
        code.add(new FieldInsnNode(Opcodes.GETFIELD, OWNER, "path", STRING));
        code.add(new FieldInsnNode(Opcodes.PUTFIELD, OWNER, "path", STRING));
        code.add(new InsnNode(Opcodes.RETURN));
        return method;
    }

    private static MethodNode twoArg() {
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "(" + STRING + STRING + ")V", null, null);
        InsnList code = method.instructions;
        code.add(new VarInsnNode(Opcodes.ALOAD, 0));
        code.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false));
        code.add(new VarInsnNode(Opcodes.ALOAD, 1));
        code.add(new VarInsnNode(Opcodes.ALOAD, 2));
        code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, OWNER, "fromNamespaceAndPath",
                "(" + STRING + STRING + ")" + SELF, false));
        code.add(new VarInsnNode(Opcodes.ASTORE, 3));
        code.add(new VarInsnNode(Opcodes.ALOAD, 0));
        code.add(new VarInsnNode(Opcodes.ALOAD, 3));
        code.add(new FieldInsnNode(Opcodes.GETFIELD, OWNER, "namespace", STRING));
        code.add(new FieldInsnNode(Opcodes.PUTFIELD, OWNER, "namespace", STRING));
        code.add(new VarInsnNode(Opcodes.ALOAD, 0));
        code.add(new VarInsnNode(Opcodes.ALOAD, 3));
        code.add(new FieldInsnNode(Opcodes.GETFIELD, OWNER, "path", STRING));
        code.add(new FieldInsnNode(Opcodes.PUTFIELD, OWNER, "path", STRING));
        code.add(new InsnNode(Opcodes.RETURN));
        return method;
    }
}
