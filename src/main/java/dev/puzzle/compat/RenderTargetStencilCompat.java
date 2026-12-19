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
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/** NeoForge patches {@code com.mojang.blaze3d.pipeline.RenderTarget} with stencil support: {@code enableStencil()}, {@code disableStencil()} and {@code isStencilEnabled()}, plus a combined… */
public final class RenderTargetStencilCompat {

    private static final String TARGET = "com.mojang.blaze3d.pipeline.RenderTarget";
    private static final String INTERNAL = "com/mojang/blaze3d/pipeline/RenderTarget";
    private static final String HELPERS = "dev/puzzle/compat/RenderTargetStencilCompat";
    private static final String FIELD = "stencilEnabled";

    private static final int GL_DEPTH_COMPONENT = 6402;
    private static final int GL_FLOAT = 5126;
    private static final int GL_DEPTH_ATTACHMENT = 36096;
    private static final int GL_DEPTH_STENCIL = 34041;
    private static final int GL_DEPTH24_STENCIL8 = 35056;
    private static final int GL_UNSIGNED_INT = 5125;

    private static volatile Field stencilField;

    private RenderTargetStencilCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;

        boolean hasField = false;
        for (org.objectweb.asm.tree.FieldNode field : node.fields) {
            if (FIELD.equals(field.name)) {
                hasField = true;
            }
        }
        if (!hasField) {
            node.visitField(Opcodes.ACC_PRIVATE, FIELD, "Z", null, null).visitEnd();
            changed = true;
        }

        boolean hasEnable = false;
        boolean hasDisable = false;
        boolean hasIsEnabled = false;
        for (MethodNode method : node.methods) {
            if ("enableStencil".equals(method.name) && "()V".equals(method.desc)) {
                hasEnable = true;
            } else if ("disableStencil".equals(method.name) && "()V".equals(method.desc)) {
                hasDisable = true;
            } else if ("isStencilEnabled".equals(method.name) && "()Z".equals(method.desc)) {
                hasIsEnabled = true;
            } else if ("createBuffers".equals(method.name) && "(IIZ)V".equals(method.desc)) {
                if (patchCreateBuffers(method)) {
                    changed = true;
                }
            }
        }
        if (!hasEnable) {
            node.methods.add(addToggle("enableStencil", true));
            changed = true;
        }
        if (!hasDisable) {
            node.methods.add(addToggle("disableStencil", false));
            changed = true;
        }
        if (!hasIsEnabled) {
            MethodNode getter = new MethodNode(Opcodes.ACC_PUBLIC, "isStencilEnabled", "()Z", null, null);
            getter.visitVarInsn(Opcodes.ALOAD, 0);
            getter.visitFieldInsn(Opcodes.GETFIELD, INTERNAL, FIELD, "Z");
            getter.visitInsn(Opcodes.IRETURN);
            getter.visitMaxs(0, 0);
            getter.visitEnd();
            node.methods.add(getter);
            changed = true;
        }

        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new FrameSafeWriter(bytes, loader);
        node.accept(writer);
        System.out.println("[Puzzle] compat: RenderTarget stencil buffer support added");
        return writer.toByteArray();
    }

    private static MethodNode addToggle(String name, boolean value) {
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, name, "()V", null, null);
        InsnList code = method.instructions;
        LabelNode done = new LabelNode();
        code.add(new VarInsnNode(Opcodes.ALOAD, 0));
        code.add(new FieldInsnNode(Opcodes.GETFIELD, INTERNAL, FIELD, "Z"));
        code.add(new JumpInsnNode(value ? Opcodes.IFNE : Opcodes.IFEQ, done));
        code.add(new VarInsnNode(Opcodes.ALOAD, 0));
        code.add(new InsnNode(value ? Opcodes.ICONST_1 : Opcodes.ICONST_0));
        code.add(new FieldInsnNode(Opcodes.PUTFIELD, INTERNAL, FIELD, "Z"));
        code.add(new VarInsnNode(Opcodes.ALOAD, 0));
        code.add(new VarInsnNode(Opcodes.ALOAD, 0));
        code.add(new FieldInsnNode(Opcodes.GETFIELD, INTERNAL, "width", "I"));
        code.add(new VarInsnNode(Opcodes.ALOAD, 0));
        code.add(new FieldInsnNode(Opcodes.GETFIELD, INTERNAL, "height", "I"));
        code.add(new VarInsnNode(Opcodes.ALOAD, 0));
        code.add(new FieldInsnNode(Opcodes.GETFIELD, INTERNAL, "useDepth", "Z"));
        code.add(new org.objectweb.asm.tree.MethodInsnNode(Opcodes.INVOKEVIRTUAL, INTERNAL, "createBuffers", "(IIZ)V", false));
        code.add(done);
        code.add(new InsnNode(Opcodes.RETURN));
        method.visitMaxs(0, 0);
        method.visitEnd();
        return method;
    }

    private static boolean patchCreateBuffers(MethodNode method) {
        List<AbstractInsnNode> insns = new ArrayList<>();
        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            insns.add(insn);
        }
        int depthTexImage = -1;
        for (int i = 0; i < insns.size(); i++) {
            AbstractInsnNode insn = insns.get(i);
            if (insn instanceof org.objectweb.asm.tree.MethodInsnNode call
                    && "com/mojang/blaze3d/platform/GlStateManager".equals(call.owner)
                    && "_texImage2D".equals(call.name)) {
                depthTexImage = i;
                break;
            }
        }
        if (depthTexImage < 0) {
            return false;
        }
        int firstFormat = -1;
        int secondFormat = -1;
        int type = -1;
        for (int i = depthTexImage - 1; i >= 0; i--) {
            AbstractInsnNode insn = insns.get(i);
            if (!(insn instanceof IntInsnNode push) || push.getOpcode() != Opcodes.SIPUSH) {
                continue;
            }
            if (push.operand == GL_DEPTH_COMPONENT) {
                if (secondFormat < 0) {
                    secondFormat = i;
                } else if (firstFormat < 0) {
                    firstFormat = i;
                    break;
                }
            } else if (push.operand == GL_FLOAT && type < 0) {
                type = i;
            }
        }
        if (firstFormat < 0 || secondFormat < 0 || type < 0) {
            return false;
        }
        replaceWithHelper(method, insns.get(type), "depthType");
        replaceWithHelper(method, insns.get(secondFormat), "depthFormat");
        replaceWithHelper(method, insns.get(firstFormat), "depthStorageFormat");

        for (AbstractInsnNode insn : insns) {
            if (insn instanceof LdcInsnNode ldc && ldc.cst instanceof Integer value
                    && value == GL_DEPTH_ATTACHMENT) {
                replaceWithHelper(method, insn, "depthAttachment");
                break;
            }
        }
        return true;
    }

    private static void replaceWithHelper(MethodNode method, AbstractInsnNode target, String helper) {
        InsnList replacement = new InsnList();
        replacement.add(new VarInsnNode(Opcodes.ALOAD, 0));
        replacement.add(new org.objectweb.asm.tree.MethodInsnNode(Opcodes.INVOKESTATIC,
                HELPERS, helper, "(Ljava/lang/Object;)I", false));
        method.instructions.insertBefore(target, replacement);
        method.instructions.remove(target);
    }

    private static boolean isStencil(Object target) {
        try {
            Field field = stencilField;
            if (field == null) {
                field = target.getClass().getField(FIELD);
                stencilField = field;
            }
            return field.getBoolean(target);
        } catch (Throwable error) {
            try {
                Field field = target.getClass().getDeclaredField(FIELD);
                field.setAccessible(true);
                stencilField = field;
                return field.getBoolean(target);
            } catch (Throwable ignored) {
                return false;
            }
        }
    }

    public static int depthStorageFormat(Object target) {
        return isStencil(target) ? GL_DEPTH24_STENCIL8 : GL_DEPTH_COMPONENT;
    }

    public static int depthFormat(Object target) {
        return isStencil(target) ? GL_DEPTH_STENCIL : GL_DEPTH_COMPONENT;
    }

    public static int depthType(Object target) {
        return isStencil(target) ? GL_UNSIGNED_INT : GL_FLOAT;
    }

    public static int depthAttachment(Object target) {
        return isStencil(target) ? GL_DEPTH_STENCIL : GL_DEPTH_ATTACHMENT;
    }
}
