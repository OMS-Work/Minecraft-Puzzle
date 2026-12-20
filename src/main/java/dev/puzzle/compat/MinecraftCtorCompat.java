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
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Runs mod client entrypoints (and FMLClientSetupEvent) from inside {@code Minecraft.<init>}, right before {@code EntityRenderers.createEntityRenderers()} snapshots the renderer providers. */
public final class MinecraftCtorCompat {
    private static final String TARGET = "net/minecraft/client/renderer/entity/EntityRenderers";
    private static final String MINECRAFT = "net/minecraft/client/Minecraft";

    private MinecraftCtorCompat() {
    }

    public static boolean appliesTo(String name) {
        String normalized = name.replace('.', '/');
        return TARGET.equals(normalized) || MINECRAFT.equals(normalized);
    }

    public static byte[] patch(String name, byte[] bytes) {
        String normalized = name.replace('.', '/');
        if (MINECRAFT.equals(normalized)) {
            return patchMinecraft(bytes);
        }
        return patchEntityRenderers(bytes);
    }

    private static byte[] patchMinecraft(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        int patched = 0;
        for (MethodNode method : node.methods) {
            if (!"<init>".equals(method.name)
                    || !"(Lnet/minecraft/client/main/GameConfig;)V".equals(method.desc)) {
                continue;
            }
            AbstractInsnNode earlyTarget = null;
            AbstractInsnNode earlyFallback = null;
            for (AbstractInsnNode insn : method.instructions) {
                if (earlyTarget == null
                        && insn instanceof MethodInsnNode call
                        && call.getOpcode() == Opcodes.INVOKESTATIC
                        && "java/lang/Thread".equals(call.owner)
                        && "currentThread".equals(call.name)
                        && "()Ljava/lang/Thread;".equals(call.desc)) {
                    earlyTarget = insn;
                }
                if (earlyFallback == null
                        && insn instanceof org.objectweb.asm.tree.FieldInsnNode field
                        && field.getOpcode() == Opcodes.PUTFIELD
                        && "Ljava/io/File;".equals(field.desc)) {
                    earlyFallback = insn;
                }
            }
            InsnList earlyHook = new InsnList();
            earlyHook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/puzzle/compat/ClientInit",
                    "runEarly", "()V", false));
            if (earlyTarget != null) {
                method.instructions.insertBefore(earlyTarget, earlyHook);
                patched++;
            } else if (earlyFallback != null) {
                method.instructions.insert(earlyFallback, earlyHook);
                patched++;
            }
            for (int i = 0; i < method.instructions.size(); i++) {
                AbstractInsnNode insn = method.instructions.get(i);
                if (insn instanceof org.objectweb.asm.tree.FieldInsnNode field
                        && field.getOpcode() == Opcodes.GETSTATIC
                        && "net/minecraft/client/ResourceLoadStateTracker$ReloadReason".equals(field.owner)
                        && "INITIAL".equals(field.name)) {
                    // Walk back to the start of "this.reloadStateTracker.startReload(...)" and run client entrypoints/setup before the initial pack reload; mods register atlas sprite sources, resource reload listeners…
                    AbstractInsnNode start = insn;
                    for (int j = i - 1; j >= 0; j--) {
                        AbstractInsnNode prev = method.instructions.get(j);
                        if (prev.getOpcode() < 0) {
                            continue;
                        }
                        if (prev.getOpcode() == Opcodes.GETFIELD
                                && "reloadStateTracker".equals(((org.objectweb.asm.tree.FieldInsnNode) prev).name)) {
                            start = prev;
                            for (int k = j - 1; k >= 0; k--) {
                                AbstractInsnNode before = method.instructions.get(k);
                                if (before.getOpcode() < 0) {
                                    continue;
                                }
                                start = before;
                                break;
                            }
                            break;
                        }
                        if (prev.getOpcode() != Opcodes.ALOAD) {
                            break;
                        }
                    }
                    InsnList hook = new InsnList();
                    hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/puzzle/compat/ClientInit",
                            "run", "()V", false));
                    method.instructions.insertBefore(start, hook);
                    patched++;
                    break;
                }
            }
        }
        if (patched == 0) {
            System.out.println("[Puzzle] client init hook: Minecraft.<init> reload point not found");
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] client init hook installed in Minecraft.<init>");
        return writer.toByteArray();
    }

    private static byte[] patchEntityRenderers(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        int patched = 0;
        for (MethodNode method : node.methods) {
            if (!"<clinit>".equals(method.name)) {
                continue;
            }
            AbstractInsnNode last = method.instructions.getLast();
            while (last != null && last.getOpcode() != Opcodes.RETURN) {
                last = last.getPrevious();
            }
            if (last != null) {
                InsnList hook = new InsnList();
                hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/puzzle/compat/ClientInit",
                        "run", "()V", false));
                method.instructions.insertBefore(last, hook);
                patched++;
            }
        }
        if (patched == 0) {
            System.out.println("[Puzzle] client init hook: EntityRenderers.<clinit> not found");
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] client init hook installed in EntityRenderers.<clinit>");
        return writer.toByteArray();
    }
}
