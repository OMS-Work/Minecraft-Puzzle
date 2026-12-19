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
package dev.puzzle.kernel.patch.eventbridge;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.List;

/**
 * Bytecode engine behind one {@link EventBridgeRule}. It injects a HEAD static bridge call into the
 * rule's vanilla target method, pushing arguments according to the rule's {@link ArgMapping} list.
 *
 * <p>Safety envelope (carried over from the proven interact/right-click compat patches):</p>
 * <ul>
 *   <li>{@link ClassWriter}(0) — no {@code COMPUTE_FRAMES} pass; the continuation label carries an
 *       explicit {@code F_SAME} frame. The COMPUTE_FRAMES envelope in this repo cannot allocate new
 *       locals, and this engine deliberately adds none.</li>
 *   <li>Cancellation either returns a fixed value or a fixed static field; no parameter/result
 *       write-back yet (a later extension).</li>
 *   <li>Idempotent: a second pass on an already-bridged method leaves the bytes untouched.</li>
 * </ul>
 */
public final class EventBridgeEngine {

    private final EventBridgeRule rule;

    public EventBridgeEngine(EventBridgeRule rule) {
        this.rule = rule;
    }

    public boolean appliesTo(String className) {
        String dotted = className.replace('/', '.');
        return rule.targetOwners().contains(dotted);
    }

    public byte[] transform(String name, byte[] bytes) {
        ClassReader reader = new ClassReader(bytes);
        ClassNode node = new ClassNode();
        // Keep existing stackmap frames: ClassWriter(0) does not recompute them, so untouched
        // methods must retain their original FrameNodes (SKIP_FRAMES would drop them and the JVM
        // would fail verification on their branches).
        reader.accept(node, 0);

        MethodNode target = null;
        for (MethodNode method : node.methods) {
            if (method.name.equals(rule.targetMethod()) && method.desc.equals(rule.targetDesc())) {
                target = method;
                break;
            }
        }
        if (target == null || alreadyBridged(target)) {
            return bytes;
        }

        InsnList inject = new InsnList();
        int stack = 0;
        for (ArgMapping mapping : rule.args()) {
            pushArgument(inject, mapping);
            stack++;
        }
        inject.add(new MethodInsnNode(Opcodes.INVOKESTATIC, rule.bridgeOwner(),
                rule.bridgeMethod(), rule.bridgeDesc(), false));

        if (rule.cancelable()) {
            LabelNode cont = new LabelNode();
            inject.add(new JumpInsnNode(Opcodes.IFEQ, cont));
            emitCancel(inject, rule.cancel());
            inject.add(cont);
            inject.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
        }

        target.instructions.insert(inject);
        target.maxStack = Math.max(target.maxStack, stack + (rule.cancelable() ? 1 : 0));

        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }

    private void pushArgument(InsnList list, ArgMapping mapping) {
        switch (mapping.source()) {
            case THIS:
                list.add(new VarInsnNode(Opcodes.ALOAD, 0));
                break;
            case ARG:
                list.add(new VarInsnNode(Opcodes.ALOAD, mapping.index() + 1));
                break;
            case FIELD:
                String owner = rule.targetOwners().get(0).replace('.', '/');
                list.add(new VarInsnNode(Opcodes.ALOAD, 0));
                list.add(new FieldInsnNode(Opcodes.GETFIELD, owner, mapping.fieldName(), mapping.fieldDesc()));
                break;
            case CONST:
                pushConstant(list, mapping.constant());
                break;
            default:
                throw new IllegalStateException("unsupported arg source " + mapping.source());
        }
    }

    private void pushConstant(InsnList list, Object value) {
        if (value == null) {
            list.add(new InsnNode(Opcodes.ACONST_NULL));
        } else if (value instanceof Boolean b) {
            list.add(new InsnNode(b ? Opcodes.ICONST_1 : Opcodes.ICONST_0));
        } else if (value instanceof Integer i) {
            list.add(new LdcInsnNode(i));
        } else if (value instanceof String s) {
            list.add(new LdcInsnNode(s));
        } else {
            throw new IllegalStateException("unsupported constant " + value.getClass().getName());
        }
    }

    private void emitCancel(InsnList list, CancelAction cancel) {
        switch (cancel.kind()) {
            case RETURN_VOID:
                list.add(new InsnNode(Opcodes.RETURN));
                break;
            case RETURN_FALSE:
                list.add(new InsnNode(Opcodes.ICONST_0));
                list.add(new InsnNode(Opcodes.IRETURN));
                break;
            case RETURN_NULL:
                list.add(new InsnNode(Opcodes.ACONST_NULL));
                list.add(new InsnNode(Opcodes.ARETURN));
                break;
            case RETURN_STATIC_FIELD:
                list.add(new FieldInsnNode(Opcodes.GETSTATIC, cancel.fieldOwner(),
                        cancel.fieldName(), cancel.fieldDesc()));
                list.add(new InsnNode(Opcodes.ARETURN));
                break;
            default:
                throw new IllegalStateException("unsupported cancel action " + cancel.kind());
        }
    }

    private boolean alreadyBridged(MethodNode method) {
        for (org.objectweb.asm.tree.AbstractInsnNode insn : method.instructions) {
            if (insn instanceof MethodInsnNode methodInsn
                    && methodInsn.getOpcode() == Opcodes.INVOKESTATIC
                    && methodInsn.owner.equals(rule.bridgeOwner())
                    && methodInsn.name.equals(rule.bridgeMethod())
                    && methodInsn.desc.equals(rule.bridgeDesc())) {
                return true;
            }
        }
        return false;
    }
}
