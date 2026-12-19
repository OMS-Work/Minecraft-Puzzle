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
