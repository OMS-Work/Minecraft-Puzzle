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
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Moonlight registers a client resource pack from a common initialiser; when Minecraft does not exist yet that call throws. */
public final class MoonlightCompat {

    private static final String TARGET = "net.mehvahdjukaar.moonlight.api.platform.platform.RegHelperImpl";
    private static final String METHOD = "registerResourcePackSource";

    private MoonlightCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!TARGET.equals(name.replace('/', '.'))) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        MethodNode original = null;
        for (MethodNode method : node.methods) {
            if (METHOD.equals(method.name)) {
                original = method;
                break;
            }
        }
        if (original == null || original.name.equals("puzzle$original$" + METHOD)) {
            return bytes;
        }
        String descriptor = original.desc;
        boolean isStatic = (original.access & Opcodes.ACC_STATIC) != 0;
        original.name = "puzzle$original$" + METHOD;

        MethodNode replacement = new MethodNode(original.access, METHOD, descriptor, original.signature,
                original.exceptions == null ? null : original.exceptions.toArray(new String[0]));
        if (!isStatic) {
            replacement.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        } else {
            replacement.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        }
        replacement.instructions.add(new LdcInsnNode(Type.getObjectType(name.replace('.', '/'))));
        Type[] parameters = Type.getArgumentTypes(descriptor);
        replacement.instructions.add(new org.objectweb.asm.tree.IntInsnNode(Opcodes.BIPUSH, parameters.length));
        replacement.instructions.add(new TypeInsnNode(Opcodes.ANEWARRAY, "java/lang/Object"));
        int slot = isStatic ? 0 : 1;
        for (int index = 0; index < parameters.length; index++) {
            Type type = parameters[index];
            replacement.instructions.add(new InsnNode(Opcodes.DUP));
            replacement.instructions.add(new org.objectweb.asm.tree.IntInsnNode(Opcodes.BIPUSH, index));
            replacement.instructions.add(new VarInsnNode(type.getOpcode(Opcodes.ILOAD), slot));
            slot += type.getSize();
            String box = box(type);
            if (box != null) {
                replacement.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, box, "valueOf",
                        "(" + type.getDescriptor() + ")L" + box + ";", false));
            }
            replacement.instructions.add(new InsnNode(Opcodes.AASTORE));
        }
        replacement.instructions.add(new LdcInsnNode(descriptor));
        replacement.instructions.add(new LdcInsnNode("puzzle$original$" + METHOD));
        replacement.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                "dev/puzzle/compat/ClientReadyGuardBridge", "invokeIfReady",
                "(Ljava/lang/Object;Ljava/lang/Class;[Ljava/lang/Object;Ljava/lang/String;Ljava/lang/String;)Ljava/lang/Object;",
                false));
        Type returnType = Type.getReturnType(descriptor);
        if (returnType.getSort() == Type.VOID) {
            replacement.instructions.add(new InsnNode(Opcodes.POP));
            replacement.instructions.add(new InsnNode(Opcodes.RETURN));
        } else if (returnType.getSort() == Type.OBJECT || returnType.getSort() == Type.ARRAY) {
            replacement.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, returnType.getInternalName()));
            replacement.instructions.add(new InsnNode(Opcodes.ARETURN));
        } else {
            String box = box(returnType);
            replacement.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, box));
            replacement.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, box,
                    returnType.getClassName() + "Value", "()" + returnType.getDescriptor(), false));
            replacement.instructions.add(new InsnNode(returnType.getOpcode(Opcodes.IRETURN)));
        }
        node.methods.add(replacement);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: guarded Moonlight resource-pack registration");
        return writer.toByteArray();
    }

    private static String box(Type type) {
        return switch (type.getSort()) {
            case Type.BOOLEAN -> "java/lang/Boolean";
            case Type.CHAR -> "java/lang/Character";
            case Type.BYTE -> "java/lang/Byte";
            case Type.SHORT -> "java/lang/Short";
            case Type.INT -> "java/lang/Integer";
            case Type.FLOAT -> "java/lang/Float";
            case Type.LONG -> "java/lang/Long";
            case Type.DOUBLE -> "java/lang/Double";
            default -> null;
        };
    }
}
