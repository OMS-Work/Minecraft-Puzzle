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
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.ListIterator;

/** NeoForge patches {@code BlockEntity} with onLoad/onChunkUnload/getCapability/getSelf lifecycle hooks. */
public final class BlockEntityExtensionCompat {

    private static final String TARGET = "net/minecraft/world/level/block/entity/BlockEntity";
    private static final String EXTENSION = "net/neoforged/neoforge/common/extensions/IBlockEntityExtension";
    private static final String RENDER_BOUNDING_BOX = "getRenderBoundingBox";
    private static final String RENDER_BOUNDING_BOX_DESC = "()Lnet/minecraft/world/phys/AABB;";
    private static final String FORGE_BRIDGE = "net/minecraftforge/impl/ForgeBlockEntityBridge";
    private static final String FORGE_BRIDGE_DESC =
            "(Lnet/minecraft/world/level/block/entity/BlockEntity;)Lnet/minecraft/world/phys/AABB;";

    private BlockEntityExtensionCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;

        if (node.interfaces == null || !node.interfaces.contains(EXTENSION)) {
            node.interfaces.add(EXTENSION);
            changed = true;
        }

        for (MethodNode method : node.methods) {
            if ("setLevel".equals(method.name)
                    && "(Lnet/minecraft/world/level/Level;)V".equals(method.desc)) {
                if (injectOnLoadTrigger(method)) {
                    changed = true;
                }
            } else if ("setRemoved".equals(method.name) && "()V".equals(method.desc)) {
                if (injectOnChunkUnloadTrigger(method)) {
                    changed = true;
                }
            }
        }
        if (!hasMethod(node, RENDER_BOUNDING_BOX, RENDER_BOUNDING_BOX_DESC)) {
            MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, RENDER_BOUNDING_BOX,
                    RENDER_BOUNDING_BOX_DESC, null, null);
            method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                    FORGE_BRIDGE, RENDER_BOUNDING_BOX, FORGE_BRIDGE_DESC, false));
            method.instructions.add(new InsnNode(Opcodes.ARETURN));
            node.methods.add(method);
            changed = true;
        }

        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new FrameSafeWriter(bytes, loader);
        node.accept(writer);
        System.out.println("[Puzzle] compat: BlockEntity extension interface + lifecycle hooks + render bounding box added");
        return writer.toByteArray();
    }

    private static boolean hasMethod(ClassNode node, String name, String desc) {
        for (MethodNode method : node.methods) {
            if (name.equals(method.name) && desc.equals(method.desc)) {
                return true;
            }
        }
        return false;
    }

    /** Insert {@code if (this.level != null) this.onLoad();} just before the method return. */
    private static boolean injectOnLoadTrigger(MethodNode method) {
        AbstractInsnNode ret = findLastReturn(method);
        if (ret == null) {
            return false;
        }
        InsnList insn = new InsnList();
        LabelNode skip = new LabelNode();
        insn.add(new VarInsnNode(Opcodes.ALOAD, 0));
        insn.add(new org.objectweb.asm.tree.FieldInsnNode(Opcodes.GETFIELD,
                TARGET, "level", "Lnet/minecraft/world/level/Level;"));
        insn.add(new JumpInsnNode(Opcodes.IFNULL, skip));
        insn.add(new VarInsnNode(Opcodes.ALOAD, 0));
        insn.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, TARGET, "onLoad", "()V", false));
        insn.add(skip);
        method.instructions.insertBefore(ret, insn);
        return true;
    }

    /** Insert {@code this.onChunkUnload();} just before the method return. */
    private static boolean injectOnChunkUnloadTrigger(MethodNode method) {
        AbstractInsnNode ret = findLastReturn(method);
        if (ret == null) {
            return false;
        }
        InsnList insn = new InsnList();
        insn.add(new VarInsnNode(Opcodes.ALOAD, 0));
        insn.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, TARGET, "onChunkUnload", "()V", false));
        method.instructions.insertBefore(ret, insn);
        return true;
    }

    private static AbstractInsnNode findLastReturn(MethodNode method) {
        AbstractInsnNode last = null;
        ListIterator<AbstractInsnNode> it = method.instructions.iterator();
        while (it.hasNext()) {
            AbstractInsnNode insn = it.next();
            if (insn.getOpcode() == Opcodes.RETURN) {
                last = insn;
            }
        }
        return last;
    }
}
