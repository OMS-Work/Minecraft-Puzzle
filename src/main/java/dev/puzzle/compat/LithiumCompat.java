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
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.List;

/** lithium's inactive-navigation mixins use injection points that no longer exist in 1.21.1; their failure aborts the whole ServerLevel transform (and with it every other lithium mixin). */
public final class LithiumCompat {

    private LithiumCompat() {
    }

    public static boolean appliesTo(String name) {
        String d = name.replace('/', '.');
        return d.equals("net.caffeinemc.mods.lithium.mixin.entity.inactive_navigations.ServerLevelMixin")
                || d.equals("net.caffeinemc.mods.lithium.mixin.entity.inactive_navigations.ServerLevel$EntityCallbacksMixin");
    }

    public static byte[] patch(String name, byte[] bytes) {
        String dotted = name.replace('/', '.');
        if (!dotted.equals("net.caffeinemc.mods.lithium.mixin.entity.inactive_navigations.ServerLevelMixin")
                && !dotted.equals("net.caffeinemc.mods.lithium.mixin.entity.inactive_navigations.ServerLevel$EntityCallbacksMixin")) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = node.methods.removeIf(LithiumCompat::hasInjection);
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: dropped lithium inactive-navigation injections in " + dotted);
        return writer.toByteArray();
    }

    private static boolean hasInjection(MethodNode method) {
        return hasInjection(method.visibleAnnotations) || hasInjection(method.invisibleAnnotations);
    }

    private static boolean hasInjection(List<AnnotationNode> annotations) {
        if (annotations == null) {
            return false;
        }
        for (AnnotationNode annotation : annotations) {
            String desc = annotation.desc == null ? "" : annotation.desc;
            if (desc.contains("/injection/") || desc.contains("mixinextras")) {
                return true;
            }
        }
        return false;
    }
}
