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
 * Injects the capability detachment hook at the vanilla removal / unload entry points.
 *
 * <p>Real Forge invalidates attached capabilities when an entity or block entity is removed, and
 * drops level-scoped attachments when the level closes. This compat mirrors those entry points:
 * {@code Entity#remove(RemovalReason)}, {@code BlockEntity#setRemoved()} and {@code Level#close()}
 * each end with a call to {@code CapabilityAttachBridge.detach(this)}, which runs the detach
 * listeners and clears the owner's entries from the family {@code AttachmentService}.</p>
 *
 * <p>Idempotent: a method that already carries the bridge detach call is skipped. Frames are
 * computed through {@link FrameSafeWriter} against the game class loader.</p>
 */
public final class CapabilityDetachHookCompat {

    private static final String BRIDGE = "net/minecraftforge/impl/CapabilityAttachBridge";
    private static final String BRIDGE_DETACH_DESC = "(Ljava/lang/Object;)V";

    private static final String ENTITY = "net/minecraft/world/entity/Entity";
    private static final String BLOCK_ENTITY = "net/minecraft/world/level/block/entity/BlockEntity";
    private static final String LEVEL = "net/minecraft/world/level/Level";

    /** Root internal name → removal/unload method descriptor to hook. */
    private static final Map<String, String> TARGETS = new LinkedHashMap<>();

    static {
        TARGETS.put(ENTITY, "(Lnet/minecraft/world/entity/Entity$RemovalReason;)V");
        TARGETS.put(BLOCK_ENTITY, "()V");
        TARGETS.put(LEVEL, "()V");
    }

    private CapabilityDetachHookCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGETS.containsKey(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        String internal = name.replace('.', '/');
        String desc = TARGETS.get(internal);
        if (desc == null) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        int patched = 0;
        for (MethodNode method : node.methods) {
            if (!isHookTarget(internal, method, desc) || alreadyHooked(method)) {
                continue;
            }
            AbstractInsnNode ret = findLastReturn(method);
            if (ret == null) {
                continue;
            }
            InsnList hook = new InsnList();
            hook.add(new VarInsnNode(Opcodes.ALOAD, 0));
            hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE, "detach",
                    BRIDGE_DETACH_DESC, false));
            method.instructions.insertBefore(ret, hook);
            patched++;
        }
        if (patched == 0) {
            return bytes;
        }
        ClassWriter writer = new FrameSafeWriter(bytes, loader);
        node.accept(writer);
        System.out.println("[Puzzle] compat: capability detach hook installed in " + internal
                + " (" + patched + " method)");
        return writer.toByteArray();
    }

    private static boolean isHookTarget(String internal, MethodNode method, String desc) {
        if ("()V".equals(desc)) {
            // BlockEntity#setRemoved() and Level#close() share the no-arg void descriptor; match by
            // method name so the two roots do not hook each other's lifecycle methods.
            String expectedName = BLOCK_ENTITY.equals(internal) ? "setRemoved" : "close";
            return expectedName.equals(method.name) && desc.equals(method.desc);
        }
        return "remove".equals(method.name) && desc.equals(method.desc);
    }

    private static boolean alreadyHooked(MethodNode method) {
        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null;
             insn = insn.getNext()) {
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
