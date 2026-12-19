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
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

/** Vanilla's {@code PoiType} record wraps its state set in {@code Set.copyOf}, which is immutable. */
public final class PoiTypeCompat {

    private static final String TARGET = "net.minecraft.world.entity.ai.village.poi.PoiType";
    private static final String SET_COPY_OF = "java/util/Set";
    private static final String BRIDGE = "dev/puzzle/compat/PoiTypeCompat";

    private PoiTypeCompat() {
    }

    public static Set<Object> mutableCopy(Collection<?> source) {
        return new LinkedHashSet<>(source == null ? Set.of() : source);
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
            if (!"<init>".equals(method.name)) {
                continue;
            }
            for (int i = 0; i < method.instructions.size(); i++) {
                AbstractInsnNode insn = method.instructions.get(i);
                if (insn instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKESTATIC
                        && SET_COPY_OF.equals(call.owner) && "copyOf".equals(call.name)
                        && "(Ljava/util/Collection;)Ljava/util/Set;".equals(call.desc)) {
                    call.owner = BRIDGE;
                    call.name = "mutableCopy";
                    call.itf = false;
                    changed = true;
                }
            }
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: PoiType.matchingStates mutable");
        return writer.toByteArray();
    }
}
