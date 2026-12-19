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
import org.objectweb.asm.tree.MethodNode;

import java.util.Set;

/** NeoForge un-finals a few vanilla members that mods override/extend. */
public final class FinalRemovalCompat {

    private static final Set<String> UNFINAL_METHODS = Set.of(
            "net.minecraft.data.tags.TagsProvider",
            "net.minecraft.data.tags.TagsProvider$TagAppender",
            "net.minecraft.world.entity.decoration.HangingEntity",
            "net.minecraft.world.entity.LivingEntity",
            "net.minecraft.data.registries.RegistriesDatapackGenerator",
            "net.minecraft.data.loot.LootTableProvider",
            "net.minecraft.core.dispenser.DefaultDispenseItemBehavior");

    private static final Set<String> UNFINAL_CLASSES = Set.of(
            "net.minecraft.network.chat.TextColor");

    private FinalRemovalCompat() {
    }

    public static boolean appliesTo(String name) {
        String d = name.replace('/', '.');
        return UNFINAL_CLASSES.contains(d) || UNFINAL_METHODS.contains(d);
    }

    public static byte[] patch(String name, byte[] bytes) {
        String dotted = name.replace('/', '.');
        boolean classRule = UNFINAL_CLASSES.contains(dotted);
        boolean methodRule = UNFINAL_METHODS.contains(dotted);
        if (!classRule && !methodRule) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        if (classRule) {
            node.access &= ~Opcodes.ACC_FINAL;
        }
        if (methodRule) {
            for (MethodNode method : node.methods) {
                method.access &= ~Opcodes.ACC_FINAL;
            }
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: removed final members from " + dotted);
        return writer.toByteArray();
    }
}
