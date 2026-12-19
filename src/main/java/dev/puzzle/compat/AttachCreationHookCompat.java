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
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.LinkedHashMap;
import java.util.ListIterator;
import java.util.Map;

/**
 * Injects the Forge capability object-creation hook at the tail of the vanilla constructors.
 *
 * <p>For each target root, every eligible constructor ends with a call to
 * {@code net.minecraftforge.impl.CapabilityAttachBridge#onXxx(Object)}, which builds and posts the
 * {@code AttachCapabilitiesEvent} to the shared game bus. This mirrors Forge's
 * {@code ForgeEventFactory.gatherCapabilities} insertion points:
 * {@code Entity} constructor, {@code BlockEntity} constructor, {@code ItemStack} constructor and
 * {@code Level} construction.</p>
 *
 * <p>Idempotent: the transform skips any constructor that already carries the bridge call. The
 * {@link ItemStack} empty-marker constructor {@code (Void)} is intentionally left bare; only the
 * deepest delegating base constructor is hooked, so a real stack fires the attach event once.</p>
 */
public final class AttachCreationHookCompat {

    private static final String BRIDGE = "net/minecraftforge/impl/CapabilityAttachBridge";
    private static final String BRIDGE_DESC = "(Ljava/lang/Object;)V";

    private static final String ENTITY = "net/minecraft/world/entity/Entity";
    private static final String BLOCK_ENTITY = "net/minecraft/world/level/block/entity/BlockEntity";
    private static final String ITEM_STACK = "net/minecraft/world/item/ItemStack";
    private static final String LEVEL = "net/minecraft/world/level/Level";

    /** Deepest ItemStack base constructor (the {@code (Void)} empty singleton is excluded). */
    private static final String ITEM_STACK_BASE_DESC =
            "(Lnet/minecraft/world/level/ItemLike;ILnet/minecraft/core/component/PatchedDataComponentMap;)V";

    private static final Map<String, String> TARGETS = new LinkedHashMap<>();

    static {
        TARGETS.put(ENTITY, "onEntity");
        TARGETS.put(BLOCK_ENTITY, "onBlockEntity");
        TARGETS.put(ITEM_STACK, "onItemStack");
        TARGETS.put(LEVEL, "onLevel");
    }

    private AttachCreationHookCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGETS.containsKey(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        String internal = name.replace('.', '/');
        String method = TARGETS.get(internal);
        if (method == null) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        int patched = 0;
        for (MethodNode ctor : node.methods) {
            if (!"<init>".equals(ctor.name)) {
                continue;
            }
            if (ITEM_STACK.equals(internal) && !ITEM_STACK_BASE_DESC.equals(ctor.desc)) {
                continue;
            }
            if (alreadyHooked(ctor)) {
                continue;
            }
            AbstractInsnNode ret = findLastReturn(ctor);
            if (ret == null) {
                continue;
            }
            InsnList hook = new InsnList();
            hook.add(new VarInsnNode(Opcodes.ALOAD, 0));
            hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE, method, BRIDGE_DESC, false));
            ctor.instructions.insertBefore(ret, hook);
            patched++;
        }
        if (patched == 0) {
            return bytes;
        }
        ClassWriter writer = new FrameSafeWriter(bytes, loader);
        node.accept(writer);
        System.out.println("[Puzzle] compat: capability creation hook installed in " + internal
                + " (" + patched + " ctor)");
        return writer.toByteArray();
    }

    private static boolean alreadyHooked(MethodNode method) {
        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn instanceof MethodInsnNode call
                    && call.getOpcode() == Opcodes.INVOKESTATIC
                    && BRIDGE.equals(call.owner)) {
                return true;
            }
        }
        return false;
    }

    private static AbstractInsnNode findLastReturn(MethodNode method) {
        AbstractInsnNode last = null;
        ListIterator<AbstractInsnNode> it = method.instructions.iterator();
        while (it.hasNext()) {
            AbstractInsnNode insn = it.next();
            if (insn.getOpcode() == Opcodes.RETURN) {
                last = insn;
            }
        }
        return last;
    }
}
