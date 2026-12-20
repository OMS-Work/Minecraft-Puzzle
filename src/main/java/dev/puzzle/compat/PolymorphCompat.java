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
