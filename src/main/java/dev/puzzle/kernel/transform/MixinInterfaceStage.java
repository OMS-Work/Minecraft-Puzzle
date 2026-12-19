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
package dev.puzzle.kernel.transform;

import dev.puzzle.compat.MixinInterfaceRegistry;
import dev.puzzle.kernel.ClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Completes interfaces a mixin declared but Mixin itself did not graft onto the target. */
public final class MixinInterfaceStage implements ClassTransformer {

    @Override
    public dev.puzzle.kernel.TransformStage stage() {
        return dev.puzzle.kernel.TransformStage.POST;
    }

    @Override
    public String owner() {
        return "kernel:mixin-interface";
    }

    private final ClassLoader loader;

    public MixinInterfaceStage() {
        this(null);
    }

    public MixinInterfaceStage(ClassLoader loader) {
        this.loader = loader;
    }

    @Override
    public boolean appliesTo(String name) {
        if (!dev.puzzle.mixin.MixinSettings.enabled()
                || Boolean.getBoolean("puzzle.mixininterface.off")
                || dev.puzzle.mixin.MixinEngine.engineOn()
                || MixinInterfaceRegistry.isEmpty()) {
            return false;
        }
        return !MixinInterfaceRegistry.contributionsFor(name.replace('.', '/')).isEmpty();
    }

    @Override
    public byte[] transform(String name, byte[] bytes) {
        if (dev.puzzle.mixin.MixinEngine.mixinFailed(name)) {
            return bytes;
        }
        if (bytes == null) {
            return null;
        }
        String internalName = name.replace('.', '/');
        List<MixinInterfaceRegistry.Contribution> contributions =
                MixinInterfaceRegistry.contributionsFor(internalName);
        if (contributions.isEmpty()) {
            return bytes;
        }
        try {
            ClassNode node = new ClassNode();
            new ClassReader(bytes).accept(node, 0);
            Set<String> merged = new LinkedHashSet<>(node.interfaces == null ? List.of() : node.interfaces);
            for (MixinInterfaceRegistry.Contribution contribution : contributions) {
                if (contribution.interfaces() != null) {
                    for (String iface : contribution.interfaces()) {
                        if (iface.equals(internalName)) {
                            continue;
                        }
                        merged.add(iface);
                    }
                }
            }
            boolean interfaceTarget = (node.access & Opcodes.ACC_INTERFACE) != 0;
            int graftedDefaults = 0;
            if (interfaceTarget) {
                // Interface targets cannot list a super-interface with implementations; copy the mixin's default methods straight into the interface instead (e.g. PuzzlesLib Container helpers).
                for (MixinInterfaceRegistry.Contribution contribution : contributions) {
                    if (contribution.body() == null) {
                        continue;
                    }
                    for (org.objectweb.asm.tree.MethodNode source : contribution.body().methods) {
                        if ((source.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_STATIC)) != 0
                                || source.name.startsWith("<")) {
                            continue;
                        }
                        boolean exists = node.methods.stream().anyMatch(m -> m.name.equals(source.name) && m.desc.equals(source.desc));
                        if (exists) {
                            continue;
                        }
                        org.objectweb.asm.tree.MethodNode copy = new org.objectweb.asm.tree.MethodNode(
                                Opcodes.ACC_PUBLIC, source.name, source.desc, source.signature,
                                source.exceptions == null ? null : source.exceptions.toArray(new String[0]));
                        java.util.Map<org.objectweb.asm.tree.LabelNode, org.objectweb.asm.tree.LabelNode> labelMap =
                                new java.util.HashMap<>();
                        for (org.objectweb.asm.tree.AbstractInsnNode insn : source.instructions.toArray()) {
                            if (insn instanceof org.objectweb.asm.tree.LabelNode label) {
                                labelMap.put(label, new org.objectweb.asm.tree.LabelNode());
                            }
                        }
                        for (org.objectweb.asm.tree.AbstractInsnNode insn : source.instructions.toArray()) {
                            if (insn == null) {
                                continue;
                            }
                            org.objectweb.asm.tree.AbstractInsnNode cloned = insn.clone(labelMap);
                            if (cloned == null) {
                                continue;
                            }
                            if (cloned instanceof org.objectweb.asm.tree.MethodInsnNode mi
                                    && contribution.mixinInternal().equals(mi.owner)) {
                                mi.owner = internalName;
                            }
                            if (cloned instanceof org.objectweb.asm.tree.FieldInsnNode fi
                                    && contribution.mixinInternal().equals(fi.owner)) {
                                fi.owner = internalName;
                            }
                            copy.instructions.add(cloned);
                        }
                        if (source.tryCatchBlocks != null) {
                            for (org.objectweb.asm.tree.TryCatchBlockNode block : source.tryCatchBlocks) {
                                org.objectweb.asm.tree.LabelNode start = labelMap.get(block.start);
                                org.objectweb.asm.tree.LabelNode end = labelMap.get(block.end);
                                org.objectweb.asm.tree.LabelNode handler = labelMap.get(block.handler);
                                if (start != null && end != null && handler != null) {
                                    copy.tryCatchBlocks.add(new org.objectweb.asm.tree.TryCatchBlockNode(
                                            start, end, handler, block.type));
                                }
                            }
                        }
                        node.methods.add(copy);
                        graftedDefaults++;
                    }
                }
            }
            if (merged.size() == (node.interfaces == null ? 0 : node.interfaces.size()) && graftedDefaults == 0) {
                return bytes;
            }
            node.interfaces = new ArrayList<>(merged);
            ClassWriter writer = loader == null
                    ? new ClassWriter(ClassWriter.COMPUTE_MAXS)
                    : new dev.puzzle.compat.FrameSafeWriter(bytes, loader);
            node.accept(writer);
            if (Boolean.getBoolean("puzzle.debug.mixin")) {
                System.out.println("[Puzzle] interface stage " + internalName + " +"
                        + (merged.size() - contributions.size()) + " iface(s), now " + merged);
            }
            return writer.toByteArray();
        } catch (Throwable failure) {
            System.out.println("[Puzzle] interface stage failed for " + internalName + ": " + failure);
            if (Boolean.getBoolean("puzzle.debug.mixin")) {
                StackTraceElement[] stack = failure.getStackTrace();
                for (int i = 0; i < Math.min(stack.length, 8); i++) {
                    System.out.println("[Puzzle]   at " + stack[i]);
                }
            }
            return bytes;
        }
    }

    }
