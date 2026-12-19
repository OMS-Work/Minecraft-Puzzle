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
