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
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Vanilla warns when a tag was created eagerly through {@code MappedRegistry.getOrCreateTag} (Create does this for the intentionally empty {@code create:tracks} item tag) but the data pack does not… */
public final class MissingTagWarningCompat {

    private static final String TARGET = "net.minecraft.core.MappedRegistry";

    private MissingTagWarningCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"bindTags".equals(method.name) || !"(Ljava/util/Map;)V".equals(method.desc)) {
                continue;
            }
            for (int i = 0; i < method.instructions.size(); i++) {
                AbstractInsnNode insn = method.instructions.get(i);
                if (!(insn instanceof LdcInsnNode ldc) || !(ldc.cst instanceof String text)
                        || !text.startsWith("Not all defined tags for registry")) {
                    continue;
                }
                for (int j = i + 1; j < method.instructions.size(); j++) {
                    AbstractInsnNode next = method.instructions.get(j);
                    if (next instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKEINTERFACE
                            && "org/slf4j/Logger".equals(call.owner) && "warn".equals(call.name)
                            && "(Ljava/lang/String;Ljava/lang/Object;Ljava/lang/Object;)V".equals(call.desc)) {
                        call.name = "debug";
                        changed = true;
                        break;
                    }
                }
                break;
            }
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: downgraded missing tag warning to debug");
        return writer.toByteArray();
    }
}
