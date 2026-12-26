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
import org.objectweb.asm.Label;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.LocalVariableNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * NeoForge moves the full {@code ShaderInstance} initializer to the
 * {@code (ResourceProvider, ResourceLocation, VertexFormat)} constructor and makes the old
 * {@code (ResourceProvider, String, VertexFormat)} constructor delegate to it. NeoForge-only mods
 * (and Iris shader mixins, which inject at the GsonHelper.parse call inside the new constructor)
 * depend on that layout. Puzzle mirrors the layout here.
 */
public final class ShaderInstanceCompat {

    private static final String OWNER = "net/minecraft/client/renderer/ShaderInstance";
    private static final String RESOLVER = "$puzzle$resolveShaderLocation";
    private static final String SHADER_NAME = "$puzzle$shaderName";
    private static final String RL = "net/minecraft/resources/ResourceLocation";
    private static final String PROVIDER = "net/minecraft/server/packs/resources/ResourceProvider";
    private static final String FORMAT = "com/mojang/blaze3d/vertex/VertexFormat";
    private static final String STRING_CTOR_DESC =
            "(L" + PROVIDER + ";Ljava/lang/String;L" + FORMAT + ";)V";
    private static final String RL_CTOR_DESC =
            "(L" + PROVIDER + ";L" + RL + ";L" + FORMAT + ";)V";

    private ShaderInstanceCompat() {
    }

    public static boolean appliesTo(String name) {
        return OWNER.replace('/', '.').equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, ClassReader.EXPAND_FRAMES);

        MethodNode original = null;
        boolean hasRlCtor = false;
        boolean hasResolver = false;
        boolean hasShaderName = false;
        for (MethodNode method : node.methods) {
            if ("<init>".equals(method.name) && STRING_CTOR_DESC.equals(method.desc)) {
                original = method;
            }
            if ("<init>".equals(method.name) && RL_CTOR_DESC.equals(method.desc)) {
                hasRlCtor = true;
            }
            if (RESOLVER.equals(method.name)) {
                hasResolver = true;
            }
            if (SHADER_NAME.equals(method.name)) {
                hasShaderName = true;
            }
        }

        for (MethodNode method : node.methods) {
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; ) {
                AbstractInsnNode next = insn.getNext();
                if (insn instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKESTATIC
                        && RL.equals(call.owner) && "withDefaultNamespace".equals(call.name)
                        && ("(Ljava/lang/String;)L" + RL + ";").equals(call.desc)) {
                    call.owner = OWNER;
                    call.name = RESOLVER;
                }
                insn = next;
            }
        }

        if (original != null && !hasRlCtor) {
            moveConstructor(node, original);
        }
        if (!hasResolver) {
            addResolver(node);
        }
        if (!hasShaderName) {
            addShaderName(node);
        }

        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static void moveConstructor(ClassNode node, MethodNode original) {
        int index = node.methods.indexOf(original);
        String[] exceptions = original.exceptions == null ? null : original.exceptions.toArray(new String[0]);
        for (AbstractInsnNode insn = original.instructions.getFirst(); insn != null; ) {
            AbstractInsnNode next = insn.getNext();
            if (insn instanceof VarInsnNode load && load.getOpcode() == Opcodes.ALOAD && load.var == 2) {
                if (next instanceof FieldInsnNode put && put.getOpcode() == Opcodes.PUTFIELD
                        && OWNER.equals(put.owner) && "name".equals(put.name)) {
                    original.instructions.insert(load, new MethodInsnNode(Opcodes.INVOKESTATIC, OWNER,
                            SHADER_NAME, "(L" + RL + ";)Ljava/lang/String;", false));
                } else if (next instanceof InvokeDynamicInsnNode indy) {
                    original.instructions.insert(load, new MethodInsnNode(Opcodes.INVOKEVIRTUAL, RL,
                            "toString", "()Ljava/lang/String;", false));
                }
            }
            if (insn instanceof FrameNode frame && frame.local != null && frame.local.size() > 2
                    && "java/lang/String".equals(frame.local.get(2))) {
                frame.local.set(2, RL);
            }
            insn = next;
        }
        if (original.localVariables != null) {
            for (LocalVariableNode local : original.localVariables) {
                if (local.index == 2 && "Ljava/lang/String;".equals(local.desc)) {
                    local.desc = "L" + RL + ";";
                    local.signature = null;
                }
            }
        }
        MethodNode rl = new MethodNode(original.access, "<init>", RL_CTOR_DESC, original.signature, exceptions);
        original.accept(rl);

        MethodNode delegating = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", STRING_CTOR_DESC, null, exceptions);
        delegating.visitCode();
        delegating.visitVarInsn(Opcodes.ALOAD, 0);
        delegating.visitVarInsn(Opcodes.ALOAD, 1);
        delegating.visitVarInsn(Opcodes.ALOAD, 2);
        delegating.visitMethodInsn(Opcodes.INVOKESTATIC, RL, "parse",
                "(Ljava/lang/String;)L" + RL + ";", false);
        delegating.visitVarInsn(Opcodes.ALOAD, 3);
        delegating.visitMethodInsn(Opcodes.INVOKESPECIAL, OWNER, "<init>", RL_CTOR_DESC, false);
        delegating.visitInsn(Opcodes.RETURN);
        delegating.visitMaxs(0, 0);
        delegating.visitEnd();

        node.methods.set(index, delegating);
        node.methods.add(rl);
    }

    private static void addShaderName(ClassNode node) {
        MethodNode mv = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, SHADER_NAME,
                "(L" + RL + ";)Ljava/lang/String;", null, null);
        mv.visitCode();
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, RL, "getNamespace", "()Ljava/lang/String;", false);
        mv.visitLdcInsn("minecraft");
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/String", "equals",
                "(Ljava/lang/Object;)Z", false);
        Label nonMinecraft = new Label();
        mv.visitJumpInsn(Opcodes.IFEQ, nonMinecraft);
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, RL, "getPath", "()Ljava/lang/String;", false);
        mv.visitInsn(Opcodes.ARETURN);
        mv.visitLabel(nonMinecraft);
        mv.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, RL, "toString", "()Ljava/lang/String;", false);
        mv.visitInsn(Opcodes.ARETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        node.methods.add(mv);
    }

    private static void addResolver(ClassNode node) {
        MethodNode mv = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, RESOLVER,
                "(Ljava/lang/String;)L" + RL + ";", null, null);
        mv.visitCode();
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitIntInsn(Opcodes.BIPUSH, ':');
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/String", "indexOf", "(I)I", false);
        mv.visitVarInsn(Opcodes.ISTORE, 1);
        mv.visitVarInsn(Opcodes.ILOAD, 1);
        Label namespaced = new Label();
        mv.visitJumpInsn(Opcodes.IFGE, namespaced);
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, RL, "withDefaultNamespace",
                "(Ljava/lang/String;)L" + RL + ";", false);
        mv.visitInsn(Opcodes.ARETURN);
        mv.visitLabel(namespaced);
        mv.visitFrame(Opcodes.F_FULL, 2, new Object[] {"java/lang/String", Opcodes.INTEGER}, 0, new Object[0]);
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitIntInsn(Opcodes.BIPUSH, '/');
        mv.visitVarInsn(Opcodes.ILOAD, 1);
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/String", "lastIndexOf", "(II)I", false);
        mv.visitVarInsn(Opcodes.ISTORE, 2);
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitVarInsn(Opcodes.ILOAD, 2);
        mv.visitInsn(Opcodes.ICONST_1);
        mv.visitInsn(Opcodes.IADD);
        mv.visitVarInsn(Opcodes.ILOAD, 1);
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/String", "substring", "(II)Ljava/lang/String;", false);
        mv.visitVarInsn(Opcodes.ASTORE, 3);
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitInsn(Opcodes.ICONST_0);
        mv.visitVarInsn(Opcodes.ILOAD, 2);
        mv.visitInsn(Opcodes.ICONST_1);
        mv.visitInsn(Opcodes.IADD);
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/String", "substring", "(II)Ljava/lang/String;", false);
        mv.visitVarInsn(Opcodes.ASTORE, 4);
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitVarInsn(Opcodes.ILOAD, 1);
        mv.visitInsn(Opcodes.ICONST_1);
        mv.visitInsn(Opcodes.IADD);
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/String", "substring", "(I)Ljava/lang/String;", false);
        mv.visitVarInsn(Opcodes.ASTORE, 5);
        mv.visitTypeInsn(Opcodes.NEW, RL);
        mv.visitInsn(Opcodes.DUP);
        mv.visitVarInsn(Opcodes.ALOAD, 3);
        mv.visitVarInsn(Opcodes.ALOAD, 4);
        mv.visitVarInsn(Opcodes.ALOAD, 5);
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/String", "concat",
                "(Ljava/lang/String;)Ljava/lang/String;", false);
        mv.visitMethodInsn(Opcodes.INVOKESPECIAL, RL, "<init>", "(Ljava/lang/String;Ljava/lang/String;)V", false);
        mv.visitInsn(Opcodes.ARETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        node.methods.add(mv);
    }
}
