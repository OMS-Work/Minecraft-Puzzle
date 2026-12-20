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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;

/**
 * Injects the capability detachment hook at the vanilla removal / unload entry points.
 *
 * <p>Real Forge invalidates attached capabilities when an entity or block entity is removed, and
 * drops level-scoped attachments when the level closes. This compat mirrors the removal / unload
 * paths that exist in 1.21.1 (signatures verified with {@code javap} against the mojmap game
 * jar):</p>
 * <ul>
 *   <li>{@code Entity#remove(RemovalReason)}; {@code Entity#discard()}; {@code
 *       Entity#setRemoved(RemovalReason)} — detach the entity;</li>
 *   <li>{@code BlockEntity#setRemoved()} — detach the block entity;</li>
 *   <li>{@code Level#close()} — detach the level; {@code Level#removeBlockEntity(BlockPos)} —
 *       detach the block entity at the position;</li>
 *   <li>{@code ServerLevel#removePlayerImmediately(ServerPlayer, RemovalReason)} — detach the
 *       removed player; {@code ServerLevel#unload(LevelChunk)} — detach the chunk's block
 *       entities.</li>
 * </ul>
 *
 * <p>Each hooked method ends with a call to {@code CapabilityAttachBridge.detach(...)} (or the
 * block-entity-at / chunk helpers), which runs the detach listeners, invalidates the handed-out
 * optionals and clears the owner's entries from the family {@code AttachmentService}.</p>
 *
 * <p>Idempotent: a method that already carries the bridge detach call is skipped. Frames are
 * computed through {@link FrameSafeWriter} against the game class loader. Methods that do not
 * exist in 1.21.1 are not invented here; the unloaded paths not covered are listed in the forge
 * compatibility report.</p>
 */
public final class CapabilityDetachHookCompat {

    private static final String BRIDGE = "net/minecraftforge/impl/CapabilityAttachBridge";

    private static final String ENTITY = "net/minecraft/world/entity/Entity";
    private static final String BLOCK_ENTITY = "net/minecraft/world/level/block/entity/BlockEntity";
    private static final String LEVEL = "net/minecraft/world/level/Level";
    private static final String SERVER_LEVEL = "net/minecraft/server/level/ServerLevel";

    /** What the hook detaches: the owner itself, the argument, or a position/chunk lookup. */
    private enum Target {
        SELF, ARG1, BLOCK_ENTITY_AT, CHUNK
    }

    /** One removal / unload injection point: method name + descriptor and detachment target. */
    private record Hook(String method, String desc, Target target) {
    }

    private static final Map<String, List<Hook>> TARGETS = new LinkedHashMap<>();

    static {
        List<Hook> entity = new ArrayList<>();
        entity.add(new Hook("remove",
                "(Lnet/minecraft/world/entity/Entity$RemovalReason;)V", Target.SELF));
        entity.add(new Hook("discard", "()V", Target.SELF));
        entity.add(new Hook("setRemoved",
                "(Lnet/minecraft/world/entity/Entity$RemovalReason;)V", Target.SELF));
        TARGETS.put(ENTITY, entity);

        List<Hook> blockEntity = new ArrayList<>();
        blockEntity.add(new Hook("setRemoved", "()V", Target.SELF));
        TARGETS.put(BLOCK_ENTITY, blockEntity);

        List<Hook> level = new ArrayList<>();
        level.add(new Hook("close", "()V", Target.SELF));
        level.add(new Hook("removeBlockEntity", "(Lnet/minecraft/core/BlockPos;)V",
                Target.BLOCK_ENTITY_AT));
        TARGETS.put(LEVEL, level);

        List<Hook> serverLevel = new ArrayList<>();
        serverLevel.add(new Hook("removePlayerImmediately",
                "(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/entity/Entity$RemovalReason;)V",
                Target.ARG1));
        serverLevel.add(new Hook("unload", "(Lnet/minecraft/world/level/chunk/LevelChunk;)V",
                Target.CHUNK));
        TARGETS.put(SERVER_LEVEL, serverLevel);
    }

    private CapabilityDetachHookCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGETS.containsKey(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        String internal = name.replace('.', '/');
        List<Hook> hooks = TARGETS.get(internal);
        if (hooks == null) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        int patched = 0;
        for (MethodNode method : node.methods) {
            Hook hook = matchHook(hooks, method);
            if (hook == null || alreadyHooked(method)) {
                continue;
            }
            AbstractInsnNode ret = findLastReturn(method);
            if (ret == null) {
                continue;
            }
            InsnList injection = new InsnList();
            switch (hook.target()) {
                case SELF -> {
                    injection.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    injection.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE, "detach",
                            "(Ljava/lang/Object;)V", false));
                }
                case ARG1 -> {
                    injection.add(new VarInsnNode(Opcodes.ALOAD, 1));
                    injection.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE, "detach",
                            "(Ljava/lang/Object;)V", false));
                }
                case BLOCK_ENTITY_AT -> {
                    injection.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    injection.add(new VarInsnNode(Opcodes.ALOAD, 1));
                    injection.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE,
                            "detachBlockEntityAt",
                            "(Ljava/lang/Object;Ljava/lang/Object;)V", false));
                }
                case CHUNK -> {
                    injection.add(new VarInsnNode(Opcodes.ALOAD, 1));
                    injection.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE, "detachChunk",
                            "(Ljava/lang/Object;)V", false));
                }
            }
            method.instructions.insertBefore(ret, injection);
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

    private static Hook matchHook(List<Hook> hooks, MethodNode method) {
        for (Hook hook : hooks) {
            if (hook.method().equals(method.name) && hook.desc().equals(method.desc)) {
                return hook;
            }
        }
        return null;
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
