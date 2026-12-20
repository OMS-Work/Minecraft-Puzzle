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
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** Vanilla keeps {@code Blocks.never(...)} and {@code BlockBehaviour.never(...)} private, while NeoForge widens every overload. */
public final class BlockNeverAccessCompat {

    private static final String BLOCKS = "net/minecraft/world/level/block/Blocks";
    private static final String BLOCK_BEHAVIOUR = "net/minecraft/world/level/block/state/BlockBehaviour";

    private BlockNeverAccessCompat() {
    }

    public static boolean appliesTo(String name) {
        String dotted = name.replace('/', '.');
        return BLOCKS.replace('/', '.').equals(dotted) || BLOCK_BEHAVIOUR.replace('/', '.').equals(dotted);
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, 0);
        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String method, String descriptor, String signature,
                                             String[] exceptions) {
                int updated = access;
                if (("never".equals(method) || "leaves".equals(method))
                        && (updated & (Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED)) != 0) {
                    updated = (updated & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PUBLIC;
                }
                return super.visitMethod(updated, method, descriptor, signature, exceptions);
            }
        };
        reader.accept(visitor, 0);
        return writer.toByteArray();
    }
}
