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
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Applies NeoForge's patch to {@code BiomeSpecialEffects$GrassColorModifier}: turns the vanilla abstract {@code modifyColor} into a concrete delegate-backed method, adds the {@code ColorModifier}… */
public final class GrassColorModifierCompat {
    private static final String TARGET = "net/minecraft/world/level/biome/BiomeSpecialEffects$GrassColorModifier";
    private static final String COLOR_MODIFIER =
            "net/minecraft/world/level/biome/BiomeSpecialEffects$GrassColorModifier$ColorModifier";
    private static final String COLOR_MODIFIER_DESC = "L" + COLOR_MODIFIER + ";";
    private static final String EXTENSIBLE = "net/neoforged/fml/common/asm/enumextension/IExtensibleEnum";

    private GrassColorModifierCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;

        // Vanilla marks the enum abstract because modifyColor was abstract; once it delegates (NeoForge patch), the enum itself must be concrete so extended constants can be instantiated via the new…
        if ((node.access & Opcodes.ACC_ABSTRACT) != 0) {
            node.access &= ~Opcodes.ACC_ABSTRACT;
            changed = true;
        }

        if (node.interfaces == null) {
            node.interfaces = new java.util.ArrayList<>();
        }
        if (!node.interfaces.contains(EXTENSIBLE)) {
            node.interfaces.add(EXTENSIBLE);
            changed = true;
        }
        if (node.fields.stream().noneMatch(f -> "delegate".equals(f.name))) {
            node.fields.add(new FieldNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL, "delegate",
                    COLOR_MODIFIER_DESC, null, null));
            changed = true;
        }

        // Existing synthetic enum constructor: (String,int,String) -> initialise delegate = null.
        for (MethodNode m : node.methods) {
            if (!"<init>".equals(m.name) || !"(Ljava/lang/String;ILjava/lang/String;)V".equals(m.desc)) {
                continue;
            }
            boolean hasInit = false;
            for (AbstractInsnNode insn : m.instructions) {
                if (insn instanceof FieldInsnNode f && f.getOpcode() == Opcodes.PUTFIELD
                        && "delegate".equals(f.name)) {
                    hasInit = true;
                    break;
                }
            }
            if (!hasInit) {
                InsnList list = new InsnList();
                list.add(new VarInsnNode(Opcodes.ALOAD, 0));
                list.add(new InsnNode(Opcodes.ACONST_NULL));
                list.add(new FieldInsnNode(Opcodes.PUTFIELD, TARGET, "delegate", COLOR_MODIFIER_DESC));
                for (AbstractInsnNode insn : m.instructions.toArray()) {
                    if (insn.getOpcode() == Opcodes.RETURN) {
                        m.instructions.insertBefore(insn, list);
                        break;
                    }
                }
                m.maxStack = Math.max(m.maxStack, 2);
                changed = true;
            }
        }

        String ctorDesc = "(Ljava/lang/String;ILjava/lang/String;" + COLOR_MODIFIER_DESC + ")V";
        boolean hasCtor = node.methods.stream().anyMatch(m -> "<init>".equals(m.name) && ctorDesc.equals(m.desc));
        if (!hasCtor) {
            MethodNode ctor = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", ctorDesc, null, null);
            ctor.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            ctor.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            ctor.instructions.add(new VarInsnNode(Opcodes.ILOAD, 2));
            ctor.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/lang/Enum",
                    "<init>", "(Ljava/lang/String;I)V", false));
            ctor.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            ctor.instructions.add(new VarInsnNode(Opcodes.ALOAD, 3));
            ctor.instructions.add(new FieldInsnNode(Opcodes.PUTFIELD, TARGET, "name",
                    "Ljava/lang/String;"));
            ctor.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            ctor.instructions.add(new VarInsnNode(Opcodes.ALOAD, 4));
            ctor.instructions.add(new FieldInsnNode(Opcodes.PUTFIELD, TARGET, "delegate",
                    COLOR_MODIFIER_DESC));
            ctor.instructions.add(new InsnNode(Opcodes.RETURN));
            ctor.maxStack = 2;
            ctor.maxLocals = 5;
            node.methods.add(ctor);
            changed = true;
        }

        // Vanilla declares modifyColor abstract; NeoForge replaces it with a delegate call so extended constants (which have no anonymous subclass body) work.
        for (MethodNode m : node.methods) {
            if (!"modifyColor".equals(m.name) || !"(DDI)I".equals(m.desc)) {
                continue;
            }
            if ((m.access & Opcodes.ACC_ABSTRACT) != 0) {
                m.access &= ~Opcodes.ACC_ABSTRACT;
                m.instructions.clear();
                m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                m.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, TARGET, "delegate",
                        COLOR_MODIFIER_DESC));
                m.instructions.add(new VarInsnNode(Opcodes.DLOAD, 1));
                m.instructions.add(new VarInsnNode(Opcodes.DLOAD, 3));
                m.instructions.add(new VarInsnNode(Opcodes.ILOAD, 5));
                m.instructions.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, COLOR_MODIFIER,
                        "modifyGrassColor", "(DDI)I", true));
                m.instructions.add(new InsnNode(Opcodes.IRETURN));
                m.maxStack = 6;
                m.maxLocals = 6;
                changed = true;
            }
        }

        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: GrassColorModifier extended-enum support applied");
        return writer.toByteArray();
    }
}
