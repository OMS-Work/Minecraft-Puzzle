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
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Restores Forge's {@code EntityType.getTags()}.
 *
 * <p>Forge adds {@code public Stream<TagKey<EntityType<?>>> getTags()} to {@code EntityType}
 * (mods use it to read entity tags, Tag Tooltips among them). The vanilla holder already exposes the
 * same data, so the method is appended as a one-line delegate.</p>
 */
public final class EntityTypeGetTagsCompat {

    private static final String TARGET = "net.minecraft.world.entity.EntityType";
    private static final String HOLDER_REF = "net/minecraft/core/Holder$Reference";
    private static final String HOLDER = "net/minecraft/core/Holder";
    private static final String NAME = "getTags";
    private static final String DESC = "()Ljava/util/stream/Stream;";

    private EntityTypeGetTagsCompat() {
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
        for (MethodNode existing : node.methods) {
            if (NAME.equals(existing.name) && DESC.equals(existing.desc)) {
                return bytes; // already present
            }
        }
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, NAME, DESC, null, null);
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, node.name,
                "builtInRegistryHolder", "()L" + HOLDER_REF + ";", false));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, HOLDER, "tags", DESC, true));
        method.instructions.add(new InsnNode(Opcodes.ARETURN));
        method.maxStack = 1;
        method.maxLocals = 1;
        node.methods.add(method);
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: EntityType.getTags added");
        return writer.toByteArray();
    }
}
