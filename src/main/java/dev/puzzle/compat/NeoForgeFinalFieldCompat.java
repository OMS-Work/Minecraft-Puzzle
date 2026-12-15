/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.compat;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.Opcodes;

/** NeoForge ATs strip {@code final} from a few framing fields that mods assign directly. */
public final class NeoForgeFinalFieldCompat {

    private static final String BLOCK_BEHAVIOUR = "net/minecraft/world/level/block/state/BlockBehaviour";
    private static final String BLOCK_ENTITY_TYPE = "net/minecraft/world/level/block/entity/BlockEntityType";
    private static final String VILLAGER = "net/minecraft/world/entity/npc/Villager";
    private static final String ATTRIBUTE_SUPPLIER = "net/minecraft/world/entity/ai/attributes/AttributeSupplier";
    private static final String BUTTON_BLOCK = "net/minecraft/world/level/block/ButtonBlock";

    private NeoForgeFinalFieldCompat() {
    }

    public static boolean appliesTo(String name) {
        String dotted = name.replace('/', '.');
        return BLOCK_BEHAVIOUR.replace('/', '.').equals(dotted)
                || BLOCK_ENTITY_TYPE.replace('/', '.').equals(dotted)
                || VILLAGER.replace('/', '.').equals(dotted)
                || ATTRIBUTE_SUPPLIER.replace('/', '.').equals(dotted)
                || BUTTON_BLOCK.replace('/', '.').equals(dotted);
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, 0);
        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public FieldVisitor visitField(int access, String field, String descriptor, String signature,
                                           Object value) {
                int updated = access;
                String dotted = name.replace('/', '.');
                if ("stateDefinition".equals(field)
                        || (BLOCK_ENTITY_TYPE.replace('/', '.').equals(dotted) && "validBlocks".equals(field))
                        || (VILLAGER.replace('/', '.').equals(dotted)
                                && ("WANTED_ITEMS".equals(field) || "FOOD_POINTS".equals(field)))
                        || (ATTRIBUTE_SUPPLIER.replace('/', '.').equals(dotted) && "instances".equals(field))
                        || (BUTTON_BLOCK.replace('/', '.').equals(dotted)
                                && ("type".equals(field) || "ticksToStayPressed".equals(field)))) {
                    updated = (updated & ~(Opcodes.ACC_FINAL | Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED))
                            | Opcodes.ACC_PUBLIC;
                }
                return super.visitField(updated, field, descriptor, signature, value);
            }
        };
        reader.accept(visitor, 0);
        return writer.toByteArray();
    }
}
