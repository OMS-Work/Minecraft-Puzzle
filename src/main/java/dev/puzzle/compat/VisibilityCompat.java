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

import java.util.Map;

/** Makes selected package-private vanilla members public, as several mods access them directly. */
public final class VisibilityCompat {

    private enum Policy {
        /** Only the class itself becomes public. */
        CLASS,
        /** Every declared method becomes public as well. */
        METHODS,
        /** Every declared field becomes public as well. */
        FIELDS
    }

    private static final Map<String, Policy> TARGETS = Map.ofEntries(
            Map.entry("net.minecraft.world.level.block.entity.BlockEntityType$BlockEntitySupplier", Policy.CLASS),
            Map.entry("net.minecraft.client.renderer.blockentity.BlockEntityRenderers", Policy.METHODS),
            Map.entry("net.minecraft.client.renderer.RenderStateShard", Policy.FIELDS),
            Map.entry("net.minecraft.client.renderer.item.ItemProperties", Policy.METHODS),
            Map.entry("net.minecraft.world.item.CreativeModeTab$TabVisibility", Policy.CLASS),
            Map.entry("net.minecraft.world.item.crafting.Ingredient$TagValue", Policy.METHODS),
            Map.entry("net.minecraft.world.level.block.LiquidBlock", Policy.METHODS),
            Map.entry("net.minecraft.world.level.storage.loot.parameters.LootContextParamSets", Policy.METHODS),
            Map.entry("net.minecraft.world.item.crafting.Ingredient", Policy.METHODS),
            Map.entry("net.minecraft.world.level.block.IronBarsBlock", Policy.METHODS),
            Map.entry("net.minecraft.world.level.block.CrossCollisionBlock", Policy.METHODS),
            Map.entry("net.minecraft.world.level.block.TransparentBlock", Policy.METHODS),
            Map.entry("net.minecraft.world.level.block.GlassBlock", Policy.METHODS),
            Map.entry("net.minecraft.world.level.block.HalfTransparentBlock", Policy.METHODS),
            Map.entry("net.minecraft.world.level.block.LeavesBlock", Policy.METHODS),
            Map.entry("net.minecraft.world.level.block.RotatedPillarBlock", Policy.METHODS),
            Map.entry("net.minecraft.world.level.block.StairBlock", Policy.METHODS),
            Map.entry("net.minecraft.world.level.block.SlabBlock", Policy.METHODS),
            Map.entry("net.minecraft.world.level.block.FenceBlock", Policy.METHODS),
            Map.entry("net.minecraft.world.level.block.FenceGateBlock", Policy.METHODS),
            Map.entry("net.minecraft.world.level.block.WallBlock", Policy.METHODS),
            Map.entry("net.minecraft.world.level.block.CarpetBlock", Policy.METHODS),
            Map.entry("net.minecraft.world.level.block.PaneBlock", Policy.METHODS),
            Map.entry("net.minecraft.world.level.block.ButtonBlock", Policy.METHODS),
            Map.entry("net.minecraft.world.level.block.PressurePlateBlock", Policy.METHODS),
            Map.entry("net.minecraft.world.level.block.TrapDoorBlock", Policy.METHODS),
            Map.entry("net.minecraft.world.level.block.DoorBlock", Policy.METHODS),
            Map.entry("net.minecraft.world.level.block.LanternBlock", Policy.METHODS),
            Map.entry("net.minecraft.world.level.block.LadderBlock", Policy.METHODS));

    private VisibilityCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGETS.containsKey(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        String dotted = name.replace('/', '.');
        Policy policy = TARGETS.get(dotted);
        if (policy == null) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        node.access = (node.access & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PUBLIC;
        if (policy == Policy.METHODS) {
            for (MethodNode method : node.methods) {
                method.access = (method.access & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED))
                        | Opcodes.ACC_PUBLIC;
            }
        } else if (policy == Policy.FIELDS) {
            for (org.objectweb.asm.tree.FieldNode field : node.fields) {
                field.access = (field.access & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED))
                        | Opcodes.ACC_PUBLIC;
            }
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: widened " + dotted
                + (policy == Policy.METHODS ? " (methods)" : policy == Policy.FIELDS ? " (fields)" : ""));
        return writer.toByteArray();
    }
}
