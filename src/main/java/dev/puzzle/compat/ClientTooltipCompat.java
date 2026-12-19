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
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Lets mods register custom tooltip components. */
public final class ClientTooltipCompat {
    private static final String TARGET = "net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent";
    private static final String CREATE_DESC = "(Lnet/minecraft/world/inventory/tooltip/TooltipComponent;)"
            + "Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipComponent;";
    private static final String BRIDGE = "net/neoforged/neoforge/client/event/ClientTooltipFactories";

    private ClientTooltipCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"create".equals(method.name) || !CREATE_DESC.equals(method.desc)) {
                continue;
            }
            LabelNode fallback = new LabelNode();
            InsnList head = new InsnList();
            head.add(new VarInsnNode(Opcodes.ALOAD, 0));
            head.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE, "create", CREATE_DESC, false));
            head.add(new InsnNode(Opcodes.DUP));
            head.add(new JumpInsnNode(Opcodes.IFNULL, fallback));
            head.add(new InsnNode(Opcodes.ARETURN));
            head.add(fallback);
            head.add(new InsnNode(Opcodes.POP));
            method.instructions.insert(head);
            changed = true;
        }
        if (!changed) {
            return bytes;
        }
        FrameSafeWriter writer = new FrameSafeWriter(bytes, loader);
        node.accept(writer);
        System.out.println("[Puzzle] compat: ClientTooltipComponent.create consults mod factories");
        return writer.toByteArray();
    }
}
