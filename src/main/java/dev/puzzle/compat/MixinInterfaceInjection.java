/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.compat;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Grafts the interfaces (and their simple implementations) of mod mixins onto the mixin target.
 *
 * <p>Example: {@code Changed} declares {@code @Mixin(LivingEntity.class) class ClientLivingEntityMixin
 * implements ClientLivingEntityExtender}, with the interface methods implemented by reading a mixin
 * field. Without the mixin engine, {@code (ClientLivingEntityExtender) entity} throws
 * {@code ClassCastException} inside the renderer. Copying the interface, its fields and its
 * public/protected methods restores the contract.</p>
 */
public final class MixinInterfaceInjection {

    private static final String PREFIX = "compat: mixin interfaces for ";

    /** Static hook for {@link CompatPatches} stage registration. */
    public static boolean appliesTo(String className) {
        if (Boolean.getBoolean("puzzle.mixininterface.off") || dev.puzzle.mixin.MixinEngine.engineOn()) {
            return false;
        }
        String internalName = className.replace('.', '/');
        if (internalName.endsWith("block/state/StateHolder")
                && System.getProperty("puzzle.debug.mixin") != null) {
            System.out.println("[Puzzle] graft appliesTo " + internalName + " registryEmpty="
                    + MixinInterfaceRegistry.isEmpty() + " contributions="
                    + MixinInterfaceRegistry.contributionsFor(internalName).size());
        }
        if (MixinInterfaceRegistry.isEmpty() || MixinInterfaceRegistry.contributionsFor(internalName).isEmpty()) {
            return false;
        }
        // Restrict to entity, client and content classes: engine classes (chunk/level/lighting) get
        // their behaviour from vanilla + our accessors, and grafting mixin method bodies into them
        // can silently override hot paths (observed: chunk height became 0 during world generation).
        // Blocks, block entities, items and fluids are safe to graft: mods cast those vanilla types
        // to interfaces injected by their mixins (flywheel's BlockEntityTypeExtension, for example)
        // and fail with ClassCastException when the interface is missing.
        return isEntityOrClient(internalName);
    }

    private static boolean isEntityOrClient(String internalName) {
        if (internalName.startsWith("net/minecraft/client")) {
            return true;
        }
        if (internalName.startsWith("net/minecraft/world/entity/")) {
            return true;
        }
        // Block entities / block entity types only: mixins inject fields into Block/BlockState
        // constructors, and grafting those classes while the mixin engine is partially active
        // produced NoSuchFieldError for the mixin's own injected field.
        if (internalName.startsWith("net/minecraft/world/level/block/entity/")) {
            return true;
        }
        // BlockState carries mod extension interfaces (FramedBlocks' IStateCacheAccessor stores
        // its per-state cache on BlockStateBase and casts states to that interface). Only grafted
        // while the mixin engine is off; when it runs, the mixin applies on its own.
        if (internalName.equals("net/minecraft/world/level/block/state/BlockBehaviour$BlockStateBase")) {
            return true;
        }
        if (internalName.equals("net/minecraft/world/item/Item")
                || internalName.equals("net/minecraft/world/item/BlockItem")) {
            return true;
        }
        // Server-side extension interfaces (Veil's MinecraftServerExtension, Xaero's
        // IMinecraftServer, ...) are grafted onto MinecraftServer; without them listeners cast
        // the server to the extension interface and fail with ClassCastException.
        if ("net/minecraft/server/MinecraftServer".equals(internalName)) {
            return true;
        }
        // TerraBlender grafts extension interfaces (IExtendedBiomeSource / IExtendedTheEndBiomeSource /
        // IExtendedMultiNoiseBiomeSource) onto biome sources; mods cast worldgen biome sources to them.
        if (internalName.startsWith("net/minecraft/world/level/biome/")) {
            return true;
        }
        String current = internalName;
        for (int depth = 0; depth < 8 && current != null; depth++) {
            if (current.startsWith("net/minecraft/world/entity/")) {
                return true;
            }
            current = Hierarchy.infoSuper(current);
        }
        return false;
    }

    public static byte[] patch(String className, byte[] bytes) {
        String internalName = className.replace('.', '/');
        if (internalName.endsWith("block/state/StateHolder")) {
            System.out.println("[Puzzle] graft entry " + internalName + " bytes=" + bytes.length);
        }
        List<MixinInterfaceRegistry.Contribution> contributions =
                MixinInterfaceRegistry.contributionsFor(internalName);
        if (dev.puzzle.mixin.MixinEngine.engineOn()) {
            // With the mixin engine running, only graft interfaces whose mixin config actually
            // applied. A skipped config (for example fabric's fluid-variant mixins) would otherwise
            // leave an interface on the target without its implementation (AbstractMethodError).
            List<MixinInterfaceRegistry.Contribution> applied = new ArrayList<>();
            for (MixinInterfaceRegistry.Contribution contribution : contributions) {
                if (dev.puzzle.mixin.MixinEngine.isApplied(contribution.config())) {
                    applied.add(contribution);
                }
            }
            contributions = applied;
            if (contributions.isEmpty()) {
                return bytes;
            }
        }
        if (System.getProperty("puzzle.debug.mixin") != null && internalName.contains("StateHolder")) {
            System.out.println("[Puzzle] graft probe " + internalName + " contributions="
                    + contributions.size());
            for (MixinInterfaceRegistry.Contribution c : contributions) {
                System.out.println("[Puzzle]   graft " + c.mixinInternal() + " -> " + c.interfaces());
            }
        }
        if (contributions.isEmpty()) {
            return bytes;
        }
        ClassNode target = new ClassNode();
        new ClassReader(bytes).accept(target, 0);
        Set<String> interfaces = new LinkedHashSet<>(target.interfaces == null ? List.of() : target.interfaces);
        // NeoForge adds these through its own mixins, which never run here. Attach the capability
        // interfaces to the vanilla roots so mods compiled against NeoForge resolve them.
        if ("net/minecraft/world/entity/Entity".equals(internalName)) {
            interfaces.add("net/neoforged/neoforge/attachment/IAttachmentHolder");
        }
        if ("net/minecraft/world/level/block/entity/BlockEntity".equals(internalName)) {
            interfaces.add("net/neoforged/neoforge/attachment/IAttachmentHolder");
        }
        int copiedMethods = 0;
        int copiedFields = 0;
        for (MixinInterfaceRegistry.Contribution contribution : contributions) {
            List<String> usable = new ArrayList<>();
            for (String iface : contribution.interfaces()) {
                // Interface mixins (e.g. AppleSkin's TooltipComponentMixin) extend their target
                // interface, so their declared interface list contains the target itself. Grafting
                // it onto itself creates a self-interface and recurses while loading it.
                if (iface.equals(internalName)) {
                    continue;
                }
                if (available(iface)) {
                    usable.add(iface);
                } else if (Boolean.getBoolean("puzzle.debug.mixin")) {
                    System.out.println("[Puzzle] mixin interface skipped (missing class): " + iface);
                }
            }
            if (usable.isEmpty()) {
                continue;
            }
            interfaces.addAll(usable);
            for (FieldNode field : contribution.body().fields) {
                if ((field.access & Opcodes.ACC_STATIC) != 0 || hasShadow(field.invisibleAnnotations)
                        || hasShadow(field.visibleAnnotations)) {
                    continue;
                }
                if (target.fields.stream().anyMatch(existing -> existing.name.equals(field.name)
                        && existing.desc.equals(field.desc))) {
                    continue;
                }
                target.fields.add(new FieldNode(field.access & ~Opcodes.ACC_PRIVATE,
                        field.name, field.desc, field.signature, field.value));
                copiedFields++;
            }
            boolean noCopy = Boolean.getBoolean("puzzle.mixininterface.nocopy");
            java.util.Set<String> interfaceMethods = noCopy ? java.util.Set.of() : interfaceMethods(usable);
            boolean traceTarget = "net/minecraft/world/entity/item/PrimedTnt".equals(internalName);
            if (traceTarget) {
                System.out.println("[Puzzle] mixin trace PrimedTnt contribution " + contribution.mixinInternal()
                        + " interfaces=" + contribution.interfaces() + " methods=" + contribution.body().methods.size());
            }
            List<MethodNode> copied = new ArrayList<>();
            java.util.Set<String> helperRefs = new java.util.LinkedHashSet<>();
            for (MethodNode method : contribution.body().methods) {
                if (!interfaceMethods.contains(method.name + method.desc)) {
                    continue;
                }
                if (method.name.equals("<init>") || method.name.equals("<clinit>")
                        || (method.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT | Opcodes.ACC_PRIVATE)) != 0
                        || hasShadow(method.invisibleAnnotations) || hasShadow(method.visibleAnnotations)) {
                    continue;
                }
                if (target.methods.stream().anyMatch(existing -> existing.name.equals(method.name)
                        && existing.desc.equals(method.desc))
                        || Hierarchy.inheritedMethod(target.superName, target.interfaces, method.name, method.desc)) {
                    if (Boolean.getBoolean("puzzle.debug.mixin")) {
                        System.out.println("[Puzzle] mixin interface method skipped (inherited): "
                                + contribution.mixinInternal() + "." + method.name + method.desc);
                    }
                    continue;
                }
                MethodNode copy = new MethodNode(method.access, method.name, method.desc, method.signature,
                        method.exceptions == null ? null : method.exceptions.toArray(new String[0]));
                if (traceTarget) {
                    System.out.println("[Puzzle] mixin trace PrimedTnt method " + method.name + method.desc
                            + " unsafe=" + hasUnsafeSpecial(method, contribution.mixinInternal(), internalName)
                            + " inIface=" + interfaceMethods.contains(method.name + method.desc));
                }
                if (hasUnsafeSpecial(method, contribution.mixinInternal(), internalName)) {
                    if (Boolean.getBoolean("puzzle.debug.mixin")) {
                        System.out.println("[Puzzle] mixin interface method skipped (special call): "
                                + contribution.mixinInternal() + "." + method.name);
                    }
                    continue;
                }
                for (org.objectweb.asm.tree.AbstractInsnNode insn = method.instructions.getFirst();
                        insn != null; insn = insn.getNext()) {
                    if (insn instanceof MethodInsnNode call
                            && call.owner.equals(contribution.mixinInternal())
                            && !call.name.startsWith("<")) {
                        helperRefs.add(call.name + call.desc);
                    } else if (insn instanceof org.objectweb.asm.tree.InvokeDynamicInsnNode dynamic) {
                        // Lambda bodies live as private (often instance) methods on the mixin class;
                        // remapOwners moves the bootstrap handle to the target, so copy them too.
                        for (Object argument : dynamic.bsmArgs) {
                            if (argument instanceof org.objectweb.asm.Handle handle
                                    && contribution.mixinInternal().equals(handle.getOwner())
                                    && !handle.getName().startsWith("<")) {
                                helperRefs.add(handle.getName() + handle.getDesc());
                            }
                        }
                    }
                }
                method.accept(copy);
                if (!remapOwners(copy, contribution.mixinInternal(), internalName)) {
                    if (Boolean.getBoolean("puzzle.debug.mixin")) {
                        System.out.println("[Puzzle] mixin interface method skipped (helper super call): "
                                + contribution.mixinInternal() + "." + method.name);
                    }
                    continue;
                }
                target.methods.add(copy);
                copied.add(copy);
                copiedMethods++;
            }
            // Copied interface methods may call private helpers of the mixin (Fabric's
            // ScreenExtensions delegates to ensureEventsAreInitialized). Copy those helpers too,
            // remapping their owner references to the target class.
            java.util.Set<String> wanted = new java.util.LinkedHashSet<>(helperRefs);
            boolean progressed = true;
            for (int pass = 0; progressed && pass < 8; pass++) {
                progressed = false;
                for (String signature : new ArrayList<>(wanted)) {
                    boolean exists = target.methods.stream()
                            .anyMatch(existing -> (existing.name + existing.desc).equals(signature));
                    if (exists) {
                        continue;
                    }
                    MethodNode helper = null;
                    for (MethodNode candidate : contribution.body().methods) {
                        if ((candidate.name + candidate.desc).equals(signature)) {
                            helper = candidate;
                            break;
                        }
                    }
                    if (helper == null || (helper.access & Opcodes.ACC_ABSTRACT) != 0
                            || helper.name.startsWith("<")
                            || hasShadow(helper.invisibleAnnotations) || hasShadow(helper.visibleAnnotations)) {
                        continue;
                    }
                    for (org.objectweb.asm.tree.AbstractInsnNode insn = helper.instructions.getFirst();
                            insn != null; insn = insn.getNext()) {
                        if (insn instanceof MethodInsnNode call
                                && call.owner.equals(contribution.mixinInternal())
                                && !call.name.startsWith("<")) {
                            wanted.add(call.name + call.desc);
                        } else if (insn instanceof org.objectweb.asm.tree.InvokeDynamicInsnNode dynamic) {
                            for (Object argument : dynamic.bsmArgs) {
                                if (argument instanceof org.objectweb.asm.Handle handle
                                        && contribution.mixinInternal().equals(handle.getOwner())
                                        && !handle.getName().startsWith("<")) {
                                    wanted.add(handle.getName() + handle.getDesc());
                                }
                            }
                        }
                    }
                    MethodNode copy = new MethodNode(helper.access, helper.name, helper.desc, helper.signature,
                            helper.exceptions == null ? null : helper.exceptions.toArray(new String[0]));
                    helper.accept(copy);
                    if (!remapOwners(copy, contribution.mixinInternal(), internalName)) {
                        continue;
                    }
                    target.methods.add(copy);
                    copied.add(copy);
                    copiedMethods++;
                    progressed = true;
                }
            }
        }
        List<String> merged = new ArrayList<>(interfaces);
        if (merged.equals(target.interfaces)) {
            return bytes;
        }
        copyFieldInitializers(target, contributions, internalName);
        if (Boolean.getBoolean("puzzle.debug.mixin")) {
            System.out.println("[Puzzle] mixin interfaces added to " + internalName + ": "
                    + merged.subList(target.interfaces.size(), merged.size()) + " methods=" + copiedMethods);
        }
        target.interfaces = merged;
        // Only the copied methods carry frames that mention the mixin class as "this"; rewriting
        // those entries keeps every pre-existing frame valid, so no global frame recomputation
        // (which would need a working class hierarchy resolver) is required.
        byte[] debugDump = null;
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_FRAMES) {
            @Override
            protected String getCommonSuperClass(String type1, String type2) {
                return Hierarchy.commonSuperClass(type1, type2);
            }
        };
        target.accept(writer);
        if (Boolean.getBoolean("puzzle.debug.mixin")) {
            System.out.println("[Puzzle] " + PREFIX + internalName + ": " + contributions.size()
                    + " mixin(s), " + copiedMethods + " method(s), " + copiedFields + " field(s)");
            if (internalName.contains("PrimedTnt")) {
                try {
                    java.nio.file.Files.write(java.nio.file.Path.of("/tmp/patched.tmp"),
                            writer.toByteArray());
                } catch (java.io.IOException ignored) {
                    // debug only
                }
            }
        }
        byte[] result = writer.toByteArray();
        String dumpName = System.getProperty("puzzle.debug.graft", "");
        if (!dumpName.isEmpty() && internalName.endsWith("/" + dumpName)) {
            try {
                java.nio.file.Files.write(java.nio.file.Path.of("/tmp/graft-" + dumpName + ".class"), result);
            } catch (java.io.IOException ignored) {
                // debug only
            }
        }
        if (internalName.endsWith("block/state/StateHolder")) {
            System.out.println("[Puzzle] graft result " + internalName + " interfaces="
                    + target.interfaces + " copiedMethods=" + copiedMethods
                    + " copiedFields=" + copiedFields);
        }
        return result;
    }

    /** Minimal hierarchy reader: resolves super types from class resources, never loads classes. */
    private static final class Hierarchy {
        private static final java.util.Map<String, String> SUPER = new java.util.HashMap<>();
        private static final java.util.Map<String, List<String>> INTERFACES = new java.util.HashMap<>();
        private static final java.util.Set<String> MISSING = new java.util.HashSet<>();

        static String commonSuperClass(String a, String b) {
            if (a.equals(b)) {
                return a;
            }
            if (a.equals("java/lang/Object") || b.equals("java/lang/Object")) {
                return "java/lang/Object";
            }
            java.util.Set<String> chainA = chain(a);
            String current = b;
            while (current != null) {
                if (chainA.contains(current)) {
                    return current;
                }
                current = infoSuper(current);
            }
            return "java/lang/Object";
        }

        private static java.util.Set<String> chain(String type) {
            java.util.Set<String> chain = new java.util.LinkedHashSet<>();
            String current = type;
            while (current != null && chain.add(current)) {
                current = infoSuper(current);
            }
            return chain;
        }

        /** True when a superclass or an already implemented interface declares the member. */
        static boolean inheritedMethod(String superName, List<String> interfaces, String name, String desc) {
            String current = superName;
            while (current != null) {
                if (declaresMethod(current, name, desc)) {
                    return true;
                }
                current = infoSuper(current);
            }
            if (interfaces != null) {
                for (String itf : interfaces) {
                    if (declaresMethod(itf, name, desc)) {
                        return true;
                    }
                }
            }
            return false;
        }

        private static final java.util.Map<String, java.util.Set<String>> METHODS = new java.util.HashMap<>();

        static boolean methodExistsInChain(String owner, String name, String desc) {
            java.util.Set<String> seen = new java.util.HashSet<>();
            java.util.ArrayDeque<String> pending = new java.util.ArrayDeque<>();
            pending.add(owner);
            while (!pending.isEmpty()) {
                String current = pending.poll();
                if (current == null || !seen.add(current)) {
                    continue;
                }
                if (declaresMethod(current, name, desc)) {
                    return true;
                }
                String parent = infoSuper(current);
                if (parent != null) {
                    pending.add(parent);
                }
                List<String> interfaces = INTERFACES.get(current);
                if (interfaces != null) {
                    pending.addAll(interfaces);
                }
            }
            return false;
        }

        static boolean declaresMethod(String type, String name, String desc) {
            java.util.Set<String> methods = METHODS.get(type);
            if (methods == null) {
                methods = new java.util.HashSet<>();
                try {
                    ClassLoader loader = Thread.currentThread().getContextClassLoader();
                    if (loader == null) {
                        loader = MixinInterfaceInjection.class.getClassLoader();
                    }
                    try (java.io.InputStream in = loader.getResourceAsStream(type + ".class")) {
                        if (in != null) {
                            ClassNode node = new ClassNode();
                            new ClassReader(in.readAllBytes()).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_FRAMES);
                            for (MethodNode m : node.methods) {
                                methods.add(m.name + m.desc);
                            }
                        }
                    }
                } catch (Throwable ignored) {
                    // treat unreadable types as declaring nothing
                }
                METHODS.put(type, methods);
            }
            return methods.contains(name + desc);
        }

        static String infoSuper(String type) {
            load(type);
            return SUPER.get(type);
        }

        private static void load(String type) {
            if (SUPER.containsKey(type) || MISSING.contains(type)) {
                return;
            }
            try {
                ClassLoader loader = Thread.currentThread().getContextClassLoader();
                if (loader == null) {
                    loader = MixinInterfaceInjection.class.getClassLoader();
                }
                try (java.io.InputStream in = loader.getResourceAsStream(type + ".class")) {
                    if (in == null) {
                        MISSING.add(type);
                        SUPER.put(type, null);
                        return;
                    }
                    ClassNode node = new ClassNode();
                    new ClassReader(in.readAllBytes()).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_FRAMES);
                    SUPER.put(type, node.superName);
                    INTERFACES.put(type, node.interfaces == null ? List.of() : List.copyOf(node.interfaces));
                }
            } catch (Throwable failure) {
                MISSING.add(type);
                SUPER.put(type, null);
            }
        }
    }

    /**
     * Mixin classes often initialise their own fields in a constructor that is merged into the
     * target by the real mixin engine. Without that merge the grafted methods read {@code null}
     * (Changed: {@code LivingEntityMixin.accessorySlots}). Replays the straight-line initialiser
     * expressions after every target constructor's super call.
     */
    private static void copyFieldInitializers(ClassNode target, List<MixinInterfaceRegistry.Contribution> contributions,
            String targetInternal) {
        List<org.objectweb.asm.tree.AbstractInsnNode> initializers = new ArrayList<>();
        TargetParents parents = new TargetParents(target);
        for (MixinInterfaceRegistry.Contribution contribution : contributions) {
            for (MethodNode method : contribution.body().methods) {
                if (!"<init>".equals(method.name) || method.instructions.size() == 0) {
                    continue;
                }
                List<org.objectweb.asm.tree.AbstractInsnNode> group = new ArrayList<>();
                boolean superSeen = false;
                for (org.objectweb.asm.tree.AbstractInsnNode node = method.instructions.getFirst(); node != null;
                        node = node.getNext()) {
                    if (!superSeen) {
                        if (node instanceof MethodInsnNode call && "<init>".equals(call.name)
                                && call.owner.equals(contribution.body().superName)) {
                            superSeen = true;
                        }
                        continue;
                    }
                    if (node instanceof org.objectweb.asm.tree.LabelNode
                            || node instanceof org.objectweb.asm.tree.JumpInsnNode
                            || node instanceof org.objectweb.asm.tree.LookupSwitchInsnNode
                            || node instanceof org.objectweb.asm.tree.TableSwitchInsnNode) {
                        group.clear();
                        continue;
                    }
                    group.add(node);
                    if (node instanceof FieldInsnNode put && put.getOpcode() == Opcodes.PUTFIELD
                            && put.owner.equals(contribution.mixinInternal())) {
                        if (isSimpleInitializer(group, contribution.mixinInternal())) {
                            mergeMixinReferences(target, contribution, group, targetInternal);
                            List<org.objectweb.asm.tree.AbstractInsnNode> copy = cloneGroup(group);
                            MethodNode holder = new MethodNode();
                            for (org.objectweb.asm.tree.AbstractInsnNode insn : copy) {
                                holder.instructions.add(insn);
                            }
                            if (remapOwners(holder, contribution.mixinInternal(), targetInternal)) {
                                for (org.objectweb.asm.tree.AbstractInsnNode remapped = holder.instructions.getFirst();
                                        remapped != null; remapped = remapped.getNext()) {
                                    initializers.add(remapped);
                                }
                            }
                        }
                        group.clear();
                    }
                }
            }
        }
        if (initializers.isEmpty()) {
            return;
        }
        for (MethodNode ctor : target.methods) {
            if (!"<init>".equals(ctor.name)) {
                continue;
            }
            org.objectweb.asm.tree.AbstractInsnNode insertAfter = null;
            for (org.objectweb.asm.tree.AbstractInsnNode node = ctor.instructions.getFirst(); node != null;
                    node = node.getNext()) {
                if (node instanceof MethodInsnNode call && "<init>".equals(call.name)
                        && (call.owner.equals(target.superName) || call.owner.equals(targetInternal))) {
                    insertAfter = node;
                    if (call.owner.equals(target.superName)) {
                        break;
                    }
                }
            }
            if (insertAfter == null) {
                continue;
            }
            for (org.objectweb.asm.tree.AbstractInsnNode node : cloneGroup(initializers)) {
                ctor.instructions.insert(insertAfter, node);
                insertAfter = node;
            }
        }
        if (Boolean.getBoolean("puzzle.debug.mixin")) {
            System.out.println("[Puzzle] mixin field initializers replayed in " + target.name + " ("
                    + initializers.size() + " instruction(s))");
        }
    }

    /** Copies mixin-owned static/private methods referenced by an initialiser expression. */
    private static void mergeMixinReferences(ClassNode target, MixinInterfaceRegistry.Contribution contribution,
            List<org.objectweb.asm.tree.AbstractInsnNode> group, String targetInternal) {
        String mixin = contribution.mixinInternal();
        List<String> wanted = new ArrayList<>();
        for (org.objectweb.asm.tree.AbstractInsnNode node : group) {
            if (node instanceof MethodInsnNode call && mixin.equals(call.owner)) {
                wanted.add(call.name + call.desc);
            } else if (node instanceof org.objectweb.asm.tree.InvokeDynamicInsnNode dynamic) {
                for (Object argument : dynamic.bsmArgs) {
                    if (argument instanceof org.objectweb.asm.Handle handle && mixin.equals(handle.getOwner())) {
                        wanted.add(handle.getName() + handle.getDesc());
                    }
                }
            }
        }
        for (String signature : wanted) {
            boolean exists = target.methods.stream()
                    .anyMatch(existing -> (existing.name + existing.desc).equals(signature));
            if (exists) {
                continue;
            }
            for (MethodNode method : contribution.body().methods) {
                if ((method.name + method.desc).equals(signature)) {
                    MethodNode copy = new MethodNode(method.access & ~Opcodes.ACC_ABSTRACT, method.name,
                            method.desc, method.signature,
                            method.exceptions == null ? null : method.exceptions.toArray(new String[0]));
                    method.accept(copy);
                    if (remapOwners(copy, mixin, targetInternal)) {
                        target.methods.add(copy);
                    } else if (Boolean.getBoolean("puzzle.debug.mixin")) {
                        System.out.println("[Puzzle] mixin helper not merged (unsafe): " + mixin + "." + signature);
                    }
                    break;
                }
            }
        }
    }

    private static boolean isSimpleInitializer(List<org.objectweb.asm.tree.AbstractInsnNode> group,
            String currentMixin) {
        if (group.size() < 3) {
            return false;
        }
        org.objectweb.asm.tree.AbstractInsnNode first = group.get(0);
        org.objectweb.asm.tree.AbstractInsnNode last = group.get(group.size() - 1);
        if (!(first instanceof org.objectweb.asm.tree.VarInsnNode load) || load.getOpcode() != Opcodes.ALOAD
                || load.var != 0) {
            return false;
        }
        if (!(last instanceof FieldInsnNode put) || put.getOpcode() != Opcodes.PUTFIELD) {
            return false;
        }
        for (org.objectweb.asm.tree.AbstractInsnNode node : group) {
            if (node instanceof org.objectweb.asm.tree.VarInsnNode var && var.var != 0) {
                return false;
            }
            if (node instanceof FieldInsnNode field && field.getOpcode() == Opcodes.GETFIELD) {
                return false;
            }
            if (node instanceof FieldInsnNode field) {
                if (field.getOpcode() == Opcodes.PUTFIELD && !field.owner.equals(currentMixin)) {
                    return false;
                }
                if (field.owner.contains("/mixin/") && !field.owner.equals(currentMixin)) {
                    return false;
                }
            }
            if (node instanceof org.objectweb.asm.tree.TypeInsnNode type
                    && type.desc != null && type.desc.contains("/mixin/")
                    && !type.desc.contains(currentMixin)) {
                return false;
            }
            if (node instanceof MethodInsnNode call) {
                if (call.owner.contains("/mixin/") && !call.owner.equals(currentMixin)) {
                    return false;
                }
                boolean mixinOwned = call.owner.equals(currentMixin);
                if (!mixinOwned && call.getOpcode() != Opcodes.INVOKESPECIAL
                        && !Hierarchy.methodExistsInChain(call.owner, call.name, call.desc)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static List<org.objectweb.asm.tree.AbstractInsnNode> cloneGroup(
            List<org.objectweb.asm.tree.AbstractInsnNode> group) {
        List<org.objectweb.asm.tree.AbstractInsnNode> copy = new ArrayList<>(group.size());
        for (org.objectweb.asm.tree.AbstractInsnNode node : group) {
            copy.add(node.clone(null));
        }
        return copy;
    }

    /** Cached super-name view of a class being patched. */
    private static final class TargetParents {
        private final String superName;

        TargetParents(ClassNode target) {
            this.superName = target.superName;
        }
    }

    private static final java.util.Map<String, java.util.Set<String>> INTERFACE_METHODS = new java.util.HashMap<>();

    private static java.util.Set<String> interfaceMethods(List<String> interfaces) {
        java.util.Set<String> methods = new java.util.HashSet<>();
        for (String iface : interfaces) {
            methods.addAll(interfaceMethods(iface));
        }
        return methods;
    }

    private static java.util.Set<String> interfaceMethods(String iface) {
        return INTERFACE_METHODS.computeIfAbsent(iface, key -> {
            java.util.Set<String> methods = new java.util.HashSet<>();
            try {
                ClassLoader loader = Thread.currentThread().getContextClassLoader();
                if (loader == null) {
                    loader = MixinInterfaceInjection.class.getClassLoader();
                }
                try (java.io.InputStream in = loader.getResourceAsStream(key + ".class")) {
                    if (in == null) {
                        return methods;
                    }
                    ClassNode node = new ClassNode();
                    new ClassReader(in.readAllBytes()).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_FRAMES);
                    for (MethodNode method : node.methods) {
                        methods.add(method.name + method.desc);
                    }
                }
            } catch (Throwable ignored) {
                // missing interface: no methods to match
            }
            return methods;
        });
    }

    private static boolean available(String internalName) {
        String binary = internalName.replace('/', '.');
        // Mod interfaces are only visible to the game class loader; the compat class itself is
        // loaded by the launcher, so Thread.contextClassLoader / own loader cannot see them.
        try {
            dev.puzzle.api.Puzzle.getLoader().gameClassLoader()
                    .loadClass(binary);
            return true;
        } catch (Throwable failure) {
            if (internalName.contains("ducks")) {
                System.out.println("[Puzzle] graft availability " + internalName + " -> " + failure);
            }
        }
        try {
            ClassLoader loader = Thread.currentThread().getContextClassLoader();
            if (loader == null) {
                loader = MixinInterfaceInjection.class.getClassLoader();
            }
            Class.forName(binary, false, loader);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean hasShadow(List<org.objectweb.asm.tree.AnnotationNode> annotations) {
        if (annotations == null) {
            return false;
        }
        for (org.objectweb.asm.tree.AnnotationNode annotation : annotations) {
            if (annotation.desc.contains("/Shadow;")) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasUnsafeSpecial(MethodNode method, String mixinInternal, String targetInternal) {
        for (org.objectweb.asm.tree.AbstractInsnNode instruction = method.instructions.getFirst();
             instruction != null; instruction = instruction.getNext()) {
            if (instruction instanceof org.objectweb.asm.tree.MethodInsnNode call
                    && call.getOpcode() == Opcodes.INVOKESPECIAL
                    && !call.name.equals("<init>")
                    && !targetInternal.equals(call.owner)
                    && !mixinInternal.equals(call.owner)) {
                return true;
            }
        }
        return false;
    }

    private static boolean remapOwners(MethodNode method, String mixinInternal, String targetInternal) {
        boolean safe = true;
        for (org.objectweb.asm.tree.AbstractInsnNode instruction = method.instructions.getFirst();
             instruction != null; instruction = instruction.getNext()) {
            if (instruction instanceof FieldInsnNode field && mixinInternal.equals(field.owner)) {
                field.owner = targetInternal;
            } else if (instruction instanceof MethodInsnNode call) {
                if (call.getOpcode() == Opcodes.INVOKESPECIAL && mixinInternal.equals(call.owner)) {
                    // Parent-mixin defaults/super helpers cannot be moved onto the target class.
                    safe = false;
                } else if (mixinInternal.equals(call.owner)) {
                    call.owner = targetInternal;
                }
            } else if (instruction instanceof org.objectweb.asm.tree.TypeInsnNode typeInstruction
                    && mixinInternal.equals(typeInstruction.desc)) {
                typeInstruction.desc = targetInternal;
            } else if (instruction instanceof org.objectweb.asm.tree.InvokeDynamicInsnNode dynamic) {
                if (dynamic.desc != null && dynamic.desc.contains("L" + mixinInternal + ";")) {
                    dynamic.desc = dynamic.desc.replace("L" + mixinInternal + ";", "L" + targetInternal + ";");
                }
                if (dynamic.bsm != null && mixinInternal.equals(dynamic.bsm.getOwner())) {
                    dynamic.bsm = new org.objectweb.asm.Handle(dynamic.bsm.getTag(), targetInternal,
                            dynamic.bsm.getName(), dynamic.bsm.getDesc(), dynamic.bsm.isInterface());
                }
                for (int i = 0; i < dynamic.bsmArgs.length; i++) {
                    Object argument = dynamic.bsmArgs[i];
                    if (argument instanceof org.objectweb.asm.Handle handle
                            && mixinInternal.equals(handle.getOwner())) {
                        dynamic.bsmArgs[i] = new org.objectweb.asm.Handle(handle.getTag(), targetInternal,
                                handle.getName(), handle.getDesc(), handle.isInterface());
                    } else if (argument instanceof org.objectweb.asm.Type type
                            && type.getSort() == org.objectweb.asm.Type.OBJECT
                            && mixinInternal.equals(type.getInternalName())) {
                        dynamic.bsmArgs[i] = org.objectweb.asm.Type.getObjectType(targetInternal);
                    }
                }
            } else if (instruction instanceof org.objectweb.asm.tree.LdcInsnNode ldc
                    && ldc.cst instanceof org.objectweb.asm.Type type
                    && type.getSort() == org.objectweb.asm.Type.OBJECT
                    && mixinInternal.equals(type.getInternalName())) {
                ldc.cst = org.objectweb.asm.Type.getObjectType(targetInternal);
            } else if (instruction instanceof org.objectweb.asm.tree.FrameNode frame) {
                remapFrame(frame.local, mixinInternal, targetInternal);
                remapFrame(frame.stack, mixinInternal, targetInternal);
            }
        }
        return safe;
    }

    private static void remapFrame(List<Object> entries, String mixinInternal, String targetInternal) {
        if (entries == null) {
            return;
        }
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i) instanceof String text) {
                if (text.equals(mixinInternal)) {
                    entries.set(i, targetInternal);
                } else if (text.startsWith("[L") && text.endsWith(";")
                        && text.substring(2, text.length() - 1).equals(mixinInternal)) {
                    entries.set(i, "[L" + targetInternal + ";");
                }
            }
        }
    }
}
