/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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

/**
 * Lets mods register custom tooltip components. Vanilla's
 * {@code ClientTooltipComponent.create(TooltipComponent)} throws for any component it does not know;
 * we prepend a lookup into {@code ClientTooltipFactories} and fall through to the original body when
 * no factory matches.
 */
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
