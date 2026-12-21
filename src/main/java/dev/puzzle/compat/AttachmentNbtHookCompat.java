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
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;

/** Injects the attachment NBT persistence hooks into the vanilla save / load paths. */
public final class AttachmentNbtHookCompat {

    private static final String BRIDGE = "net/minecraftforge/impl/CapabilityAttachBridge";
    private static final String BRIDGE_NBT_DESC =
            "(Ljava/lang/Object;Lnet/minecraft/nbt/Tag;Lnet/minecraft/core/HolderLookup$Provider;)V";

    private static final String ENTITY = "net/minecraft/world/entity/Entity";
    private static final String BLOCK_ENTITY = "net/minecraft/world/level/block/entity/BlockEntity";
    private static final String ITEM_STACK = "net/minecraft/world/item/ItemStack";

    private enum Mode {
        WRITE, READ
    }

    /** One save/load injection point: method name + descriptor, tag arg index, registry arg index. */
    private record Hook(Mode mode, String method, String desc, int tagArg, int registryArg) {
    }

    private static final Map<String, List<Hook>> TARGETS = new LinkedHashMap<>();

    static {
        List<Hook> entity = new ArrayList<>();
        entity.add(new Hook(Mode.WRITE, "saveWithoutId",
                "(Lnet/minecraft/nbt/CompoundTag;)Lnet/minecraft/nbt/CompoundTag;", 1, -1));
        entity.add(new Hook(Mode.READ, "load",
                "(Lnet/minecraft/nbt/CompoundTag;)V", 1, -1));
        TARGETS.put(ENTITY, entity);

        List<Hook> blockEntity = new ArrayList<>();
        blockEntity.add(new Hook(Mode.WRITE, "saveAdditional",
                "(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/core/HolderLookup$Provider;)V", 1, 2));
        blockEntity.add(new Hook(Mode.READ, "loadAdditional",
                "(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/core/HolderLookup$Provider;)V", 1, 2));
        TARGETS.put(BLOCK_ENTITY, blockEntity);

        List<Hook> itemStack = new ArrayList<>();
        itemStack.add(new Hook(Mode.WRITE, "save",
                "(Lnet/minecraft/core/HolderLookup$Provider;Lnet/minecraft/nbt/Tag;)Lnet/minecraft/nbt/Tag;",
                2, 1));
        TARGETS.put(ITEM_STACK, itemStack);
    }

    private AttachmentNbtHookCompat() {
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
            injection.add(new VarInsnNode(Opcodes.ALOAD, 0));
            injection.add(new VarInsnNode(Opcodes.ALOAD, hook.tagArg()));
            if (hook.registryArg() >= 0) {
                injection.add(new VarInsnNode(Opcodes.ALOAD, hook.registryArg()));
            } else {
                injection.add(new InsnNode(Opcodes.ACONST_NULL));
            }
            String bridgeMethod = hook.mode() == Mode.WRITE ? "writeAttachments" : "readAttachments";
            injection.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE, bridgeMethod,
                    BRIDGE_NBT_DESC, false));
            method.instructions.insertBefore(ret, injection);
            patched++;
        }
        if (patched == 0) {
            return bytes;
        }
        ClassWriter writer = new FrameSafeWriter(bytes, loader);
        node.accept(writer);
        System.out.println("[Puzzle] compat: attachment NBT hook installed in " + internal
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
