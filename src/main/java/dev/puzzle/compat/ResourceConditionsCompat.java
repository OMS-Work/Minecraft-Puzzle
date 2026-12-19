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
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/** Makes {@code ResourceConditions.register} idempotent. Fabric's API throws when a condition id is registered twice. */
public final class ResourceConditionsCompat {
    private static final String TARGET =
            "net/fabricmc/fabric/api/resource/conditions/v1/ResourceConditions";

    private ResourceConditionsCompat() {
    }

    public static boolean appliesTo(String className) {
        return TARGET.equals(className.replace('.', '/'));
    }

    public static byte[] patch(String className, byte[] bytes) {
        try {
            ClassNode node = new ClassNode();
            new ClassReader(bytes).accept(node, 0);
            boolean changed = false;
            for (MethodNode method : node.methods) {
                if (!"register".equals(method.name)
                        || !"(Lnet/fabricmc/fabric/api/resource/conditions/v1/ResourceConditionType;)V"
                                .equals(method.desc)) {
                    continue;
                }
                AbstractInsnNode newException = null;
                for (AbstractInsnNode insn : method.instructions) {
                    if (insn instanceof TypeInsnNode type && type.getOpcode() == Opcodes.NEW
                            && "java/lang/IllegalArgumentException".equals(type.desc)) {
                        newException = insn;
                        break;
                    }
                }
                if (newException == null) {
                    continue;
                }
                // Drop the construction plus ATHROW, then return normally: the duplicate id keeps whichever codec was registered last, which is what the second caller expects.
                AbstractInsnNode cursor = newException;
                while (cursor != null) {
                    AbstractInsnNode next = cursor.getNext();
                    method.instructions.remove(cursor);
                    boolean wasThrow = cursor.getOpcode() == Opcodes.ATHROW;
                    cursor = next;
                    if (wasThrow) {
                        break;
                    }
                }
                method.instructions.insertBefore(method.instructions.getLast(), new InsnNode(Opcodes.RETURN));
                changed = true;
                break;
            }
            if (!changed) {
                return bytes;
            }
            ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_FRAMES) {
                @Override
                protected String getCommonSuperClass(String type1, String type2) {
                    return "java/lang/Object";
                }
            };
            node.accept(writer);
            if (Boolean.getBoolean("puzzle.debug.registry")) {
                System.out.println("[Puzzle] compat: ResourceConditions.register made idempotent");
            }
            return writer.toByteArray();
        } catch (Throwable failure) {
            return bytes;
        }
    }
}
