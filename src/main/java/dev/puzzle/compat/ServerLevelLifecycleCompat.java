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
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Wires the server-level lifecycle chain ({@code LevelEvent.Load/Unload/Save}) into the vanilla
 * game loop:
 * <ul>
 *   <li>{@code ServerLevel} constructor tail → {@code ForgeEvents.levelLoaded(this)}</li>
 *   <li>{@code ServerLevel#save(ProgressListener, boolean, boolean)} head →
 *       {@code ForgeEvents.levelSaved(this)}</li>
 *   <li>{@code MinecraftServer#stopServer()} head → {@code ForgeEvents.levelUnloadServer(server)}
 *       which posts {@code LevelEvent.Unload} for every attached level</li>
 * </ul>
 * The post methods are guarded against null/Throwable; a missing target method leaves the class
 * bytes untouched.
 */
public final class ServerLevelLifecycleCompat {

    private static final String TARGET_LEVEL = "net.minecraft.server.level.ServerLevel";
    private static final String TARGET_SERVER = "net.minecraft.server.MinecraftServer";
    private static final String FORGE = "net/minecraftforge/impl/ForgeEvents";
    private static final String LEVEL = "net/minecraft/world/level/Level";

    private ServerLevelLifecycleCompat() {
    }

    public static boolean appliesTo(String name) {
        String normalized = name.replace('/', '.');
        return TARGET_LEVEL.equals(normalized) || TARGET_SERVER.equals(normalized);
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        if (!appliesTo(name)) {
            return bytes;
        }
        String normalized = name.replace('/', '.');
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;

        if (TARGET_LEVEL.equals(normalized)) {
            for (MethodNode method : node.methods) {
                if ("<init>".equals(method.name)) {
                    InsnList call = new InsnList();
                    call.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    call.add(new MethodInsnNode(Opcodes.INVOKESTATIC, FORGE, "levelLoaded",
                            "(L" + LEVEL + ";)V", false));
                    int returns = 0;
                    for (AbstractInsnNode insn : method.instructions.toArray()) {
                        if (insn.getOpcode() == Opcodes.RETURN) {
                            method.instructions.insertBefore(insn, clone(call));
                            returns++;
                        }
                    }
                    if (returns == 0) {
                        method.instructions.add(call);
                    }
                    method.maxStack = Math.max(method.maxStack, 2);
                    changed = true;
                } else if ("save".equals(method.name)
                        && "(Lnet/minecraft/util/ProgressListener;ZZ)V".equals(method.desc)) {
                    InsnList head = new InsnList();
                    head.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    head.add(new MethodInsnNode(Opcodes.INVOKESTATIC, FORGE, "levelSaved",
                            "(L" + LEVEL + ";)V", false));
                    method.instructions.insert(head);
                    changed = true;
                }
            }
        } else {
            for (MethodNode method : node.methods) {
                if ("stopServer".equals(method.name) && "()V".equals(method.desc)) {
                    InsnList head = new InsnList();
                    head.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    head.add(new MethodInsnNode(Opcodes.INVOKESTATIC, FORGE, "levelUnloadServer",
                            "(Ljava/lang/Object;)V", false));
                    method.instructions.insert(head);
                    changed = true;
                }
            }
        }

        if (!changed) {
            return bytes;
        }
        FrameSafeWriter writer = new FrameSafeWriter(bytes, loader);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static InsnList clone(InsnList src) {
        InsnList out = new InsnList();
        for (AbstractInsnNode insn : src.toArray()) {
            out.add(insn.clone(null));
        }
        return out;
    }
}
