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
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Polymorph installs its API singletons from mixins; with the mixin engine disabled {@code PolymorphApi.getInstance()} and {@code PolymorphWidgets.getInstance()} throw {@code "Missing Polymorph API… */
public final class PolymorphCompat {

    private static final String API = "com.illusivesoulworks.polymorph.api.PolymorphApi";
    private static final String WIDGETS = "com.illusivesoulworks.polymorph.api.client.PolymorphWidgets";
    private static final String API_IMPL = "com/illusivesoulworks/polymorph/common/PolymorphApiImpl";
    private static final String WIDGETS_IMPL = "com/illusivesoulworks/polymorph/client/PolymorphWidgetsImpl";

    private PolymorphCompat() {
    }

    public static boolean appliesTo(String name) {
        String dotted = name.replace('/', '.');
        return API.equals(dotted) || WIDGETS.equals(dotted);
    }

    public static byte[] patch(String name, byte[] bytes) {
        String dotted = name.replace('/', '.');
        String impl;
        String api;
        if (API.equals(dotted)) {
            impl = API_IMPL;
            api = API.replace('.', '/');
        } else if (WIDGETS.equals(dotted)) {
            impl = WIDGETS_IMPL;
            api = WIDGETS.replace('.', '/');
        } else {
            return bytes;
        }
        String fieldDesc = "L" + api + ";";
        String desc = "()" + fieldDesc;
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"getInstance".equals(method.name) || !desc.equals(method.desc)) {
                continue;
            }
            method.instructions.clear();
            method.tryCatchBlocks.clear();
            method.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, impl, "INSTANCE", fieldDesc));
            method.instructions.add(new InsnNode(Opcodes.ARETURN));
            changed = true;
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: Polymorph singleton wired for " + dotted);
        return writer.toByteArray();
    }
}
