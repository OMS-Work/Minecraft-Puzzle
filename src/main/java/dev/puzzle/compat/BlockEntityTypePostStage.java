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

import dev.puzzle.kernel.ClassTransformer;
import java.util.ArrayList;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Post-Mixin repair for BlockEntityType: Fabric's BlockEntityTypeMixin injects addSupportedBlock() but its constructor injection can be dropped while the class is rebuilt, leaving validBlocks… */
public final class BlockEntityTypePostStage implements ClassTransformer {

    private static final String TARGET = "net/minecraft/world/level/block/entity/BlockEntityType";
    private static final String NAME = "addSupportedBlock";
    private static final String DESC = "(Lnet/minecraft/world/level/block/Block;)V";

    @Override
    public dev.puzzle.kernel.TransformStage stage() {
        return dev.puzzle.kernel.TransformStage.POST;
    }

    @Override
    public String owner() {
        return "compat:block-entity-type-post";
    }

    @Override
    public boolean appliesTo(String name) {
        return TARGET.equals(name.replace('.', '/'));
    }

    @Override
    public byte[] transform(String name, byte[] bytes) {
        if (bytes == null) {
            return null;
        }
        try {
            ClassNode node = new ClassNode();
            new ClassReader(bytes).accept(node, 0);
            if (!TARGET.equals(node.name)) {
                return bytes;
            }
            boolean changed = false;
            for (MethodNode method : node.methods) {
                if ("<init>".equals(method.name)) {
                    var snapshot = new ArrayList<AbstractInsnNode>();
                    for (AbstractInsnNode insn = method.instructions.getFirst();
                            insn != null; insn = insn.getNext()) {
                        snapshot.add(insn);
                    }
                    for (AbstractInsnNode insn : snapshot) {
                        if (insn.getOpcode() != Opcodes.RETURN) {
                            continue;
                        }
                        InsnList copy = new InsnList();
                        copy.add(new VarInsnNode(Opcodes.ALOAD, 0));
                        copy.add(new TypeInsnNode(Opcodes.NEW, "java/util/HashSet"));
                        copy.add(new InsnNode(Opcodes.DUP));
                        copy.add(new VarInsnNode(Opcodes.ALOAD, 0));
                        copy.add(new FieldInsnNode(Opcodes.GETFIELD, node.name, "validBlocks",
                                "Ljava/util/Set;"));
                        copy.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/util/HashSet", "<init>",
                                "(Ljava/util/Collection;)V", false));
                        copy.add(new FieldInsnNode(Opcodes.PUTFIELD, node.name, "validBlocks",
                                "Ljava/util/Set;"));
                        method.instructions.insertBefore(insn, copy);
                        changed = true;
                    }
                }
            }
            boolean hasAdd = false;
            for (MethodNode method : node.methods) {
                if (!NAME.equals(method.name) || !DESC.equals(method.desc)) {
                    continue;
                }
                hasAdd = true;
                method.instructions.clear();
                method.tryCatchBlocks.clear();
                method.localVariables = null;
                method.visibleLocalVariableAnnotations = null;
                method.invisibleLocalVariableAnnotations = null;
                method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
                method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                        "dev/puzzle/bridge/BlockBridge", "addSupportedBlock",
                        "(Lnet/minecraft/world/level/block/entity/BlockEntityType;"
                                + "Lnet/minecraft/world/level/block/Block;)V", false));
                method.instructions.add(new InsnNode(Opcodes.RETURN));
                method.maxStack = 2;
                method.maxLocals = 2;
                changed = true;
            }
            if (!hasAdd) {
                MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, NAME, DESC, null, null);
                method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
                method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                        "dev/puzzle/bridge/BlockBridge", "addSupportedBlock",
                        "(Lnet/minecraft/world/level/block/entity/BlockEntityType;"
                                + "Lnet/minecraft/world/level/block/Block;)V", false));
                method.instructions.add(new InsnNode(Opcodes.RETURN));
                method.maxStack = 2;
                method.maxLocals = 2;
                node.methods.add(method);
                changed = true;
            }
            if (!changed) {
                return bytes;
            }
            ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            node.accept(writer);
            System.out.println("[Puzzle] compat: BlockEntityType validBlocks mutable after mixin");
            return writer.toByteArray();
        } catch (Throwable failure) {
            System.out.println("[Puzzle] BlockEntityType post stage failed: " + failure);
            return bytes;
        }
    }
}
