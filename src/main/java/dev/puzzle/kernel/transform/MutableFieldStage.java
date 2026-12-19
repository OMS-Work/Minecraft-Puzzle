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
package dev.puzzle.kernel.transform;

import dev.puzzle.kernel.ClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.HashSet;
import java.util.Set;

/** Clears {@code final} from fields that mixin-generated code assigns outside a constructor. */
public final class MutableFieldStage implements ClassTransformer {

    @Override
    public dev.puzzle.kernel.TransformStage stage() {
        return dev.puzzle.kernel.TransformStage.POST;
    }

    @Override
    public String owner() {
        return "kernel:mutable-field";
    }

    @Override
    public boolean appliesTo(String name) {
        return dev.puzzle.mixin.MixinSettings.enabled()
                && !Boolean.getBoolean("puzzle.mutablefield.off");
    }

    @Override
    public byte[] transform(String name, byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return bytes;
        }
        try {
            ClassNode node = new ClassNode();
            new ClassReader(bytes).accept(node, 0);
            if (node.fields == null || node.fields.isEmpty()) {
                return bytes;
            }
            Set<String> finalFields = new HashSet<>();
            for (FieldNode field : node.fields) {
                if ((field.access & Opcodes.ACC_FINAL) != 0 && (field.access & Opcodes.ACC_STATIC) == 0) {
                    finalFields.add(field.name + ":" + field.desc);
                }
            }
            if (finalFields.isEmpty()) {
                return bytes;
            }
            Set<String> written = new HashSet<>();
            for (MethodNode method : node.methods) {
                if ("<init>".equals(method.name) || "<clinit>".equals(method.name)) {
                    continue;
                }
                for (var insn : method.instructions) {
                    if (insn instanceof FieldInsnNode fieldInsn
                            && fieldInsn.getOpcode() == Opcodes.PUTFIELD
                            && fieldInsn.owner.equals(node.name)) {
                        String key = fieldInsn.name + ":" + fieldInsn.desc;
                        if (finalFields.contains(key)) {
                            written.add(key);
                        }
                    }
                }
            }
            if (written.isEmpty()) {
                return bytes;
            }
            boolean changed = false;
            for (FieldNode field : node.fields) {
                if (written.contains(field.name + ":" + field.desc) && (field.access & Opcodes.ACC_FINAL) != 0) {
                    field.access &= ~Opcodes.ACC_FINAL;
                    changed = true;
                }
            }
            if (!changed) {
                return bytes;
            }
            ClassWriter writer = new ClassWriter(0);
            node.accept(writer);
            return writer.toByteArray();
        } catch (Throwable ignored) {
            return bytes;
        }
    }
}
