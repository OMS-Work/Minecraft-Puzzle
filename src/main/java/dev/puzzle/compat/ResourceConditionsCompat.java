/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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

/**
 * Makes {@code ResourceConditions.register} idempotent.
 *
 * <p>Fabric's API throws when a condition id is registered twice. With Mixin enabled, Fabric's own
 * resource-conditions module and mods that bundle a bridge (Moonlight) both end up registering
 * {@code fabric:mod_loaded}; Fabric Loader happens to initialise the module first, Puzzle does not
 * guarantee that ordering for every jar. Re-registering the same id is harmless — the later codec
 * replaces the earlier one — so turn the duplicate error into a no-op instead of failing the whole
 * mod initialisation.</p>
 */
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
                // Drop the construction plus ATHROW, then return normally: the duplicate id keeps
                // whichever codec was registered last, which is what the second caller expects.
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
