/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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

/**
 * Completes interfaces a mixin declared but Mixin itself did not graft onto the target.
 *
 * <p>FerriteCore's {@code FastMapStateHolderMixin} copies its fields and accessors into
 * {@code StateHolder} but the resulting class never lists {@code FastMapStateHolder}, which makes
 * any {@code (FastMapStateHolder) fluidState} cast fail with {@link IncompatibleClassChangeError}.
 * The registry scan already knows the mapping (mixin class interfaces + {@code @Mixin} targets), so
 * Only runs when Mixin itself is enabled: without Mixin the members are missing and grafting just
 * the interface would turn a missing feature into an {@link AbstractMethodError}. After Mixin ran we only need to append the missing interface names. Members are deliberately not
 * copied here: Mixin already applied them, and copying twice would duplicate fields.</p>
 */
public final class MixinInterfaceStage implements ClassTransformer {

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
                // Interface targets cannot list a super-interface with implementations; copy the mixin's
                // default methods straight into the interface instead (e.g. PuzzlesLib Container helpers).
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

    private static void bindLabels(org.objectweb.asm.tree.AbstractInsnNode insn) {
        try {
            if (insn instanceof org.objectweb.asm.tree.LabelNode labelNode) {
                labelNode.getLabel();
            } else if (insn instanceof org.objectweb.asm.tree.LineNumberNode line) {
                line.start.getLabel();
            } else if (insn instanceof org.objectweb.asm.tree.JumpInsnNode jump) {
                jump.label.getLabel();
            } else if (insn instanceof org.objectweb.asm.tree.LookupSwitchInsnNode lookup) {
                lookup.dflt.getLabel();
                for (org.objectweb.asm.tree.LabelNode label : lookup.labels) {
                    label.getLabel();
                }
            } else if (insn instanceof org.objectweb.asm.tree.TableSwitchInsnNode table) {
                table.dflt.getLabel();
                for (org.objectweb.asm.tree.LabelNode label : table.labels) {
                    label.getLabel();
                }
            } else if (insn instanceof org.objectweb.asm.tree.FrameNode frame) {
                if (frame.local != null) {
                    for (Object local : frame.local) {
                        if (local instanceof org.objectweb.asm.tree.LabelNode label) {
                            label.getLabel();
                        }
                    }
                }
                if (frame.stack != null) {
                    for (Object stack : frame.stack) {
                        if (stack instanceof org.objectweb.asm.tree.LabelNode label) {
                            label.getLabel();
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }
}
