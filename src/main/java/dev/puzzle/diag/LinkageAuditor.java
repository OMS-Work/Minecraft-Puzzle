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
package dev.puzzle.diag;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ConstantDynamic;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.signature.SignatureReader;
import org.objectweb.asm.signature.SignatureVisitor;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TryCatchBlockNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Linkage auditor (kernel-diag): scans mod jars with ASM, collects every class/member symbol
 * reference, diffs them against the symbols actually provided by the runtime classpath, and
 * classifies each gap as {@code patch-rule} / {@code shim} / {@code unsupported}.
 *
 * <p>See 《forge块重构方案》§4.1. The auditor is report-only: it never transforms bytecode and
 * never blocks loading. JDK / ASM standard-library references are excluded from gap analysis;
 * array types are unwrapped to their element type before classification.</p>
 */
public final class LinkageAuditor {

    private final Map<String, ClassNode> runtimeClasses = new HashMap<>();
    private final List<String> runtimeEntryLabels = new ArrayList<>();
    private final boolean includeVanillaMembers;
    private final boolean quiet;

    public LinkageAuditor(boolean includeVanillaMembers, boolean quiet) {
        this.includeVanillaMembers = includeVanillaMembers;
        this.quiet = quiet;
    }

    /**
     * Convenience CLI entry so {@code dev.puzzle.diag.LinkageAuditor} and
     * {@code dev.puzzle.diag.LinkageAuditMain} are interchangeable on the command line.
     */
    public static void main(String[] args) throws Exception {
        LinkageAuditMain.main(args);
    }

    // ------------------------------------------------------------------ entry point

    /**
     * Runs the audit.
     *
     * @param modFiles      mod jars / {@code *.PulMod} files (already expanded from directories)
     * @param runtimeInputs runtime jars, class roots, or libs directories
     * @param gameJar       vanilla game jar label (recorded in the report; may be {@code null})
     */
    public LinkageReport audit(List<Path> modFiles, List<Path> runtimeInputs, Path gameJar) throws IOException {
        for (Path input : runtimeInputs) {
            addRuntimeEntry(input);
        }

        List<String> modNames = new ArrayList<>();
        List<ModRefs> modRefsList = new ArrayList<>();
        for (Path mod : modFiles) {
            String modName = mod.getFileName().toString();
            modNames.add(modName);
            modRefsList.add(scanMod(mod));
        }

        List<LinkageReport.Missing> missing = new ArrayList<>();
        for (int i = 0; i < modNames.size(); i++) {
            resolveMod(modNames.get(i), modRefsList.get(i), missing);
        }

        missing.sort(MISSING_ORDER);

        LinkageReport report = new LinkageReport();
        report.generatedAt = java.time.Instant.now().toString();
        report.gameJar = gameJar == null ? null : gameJar.toString();
        report.mods = modNames;
        report.runtimeEntries = runtimeEntryLabels;
        report.patchRules = dev.puzzle.kernel.patch.PatchRules.current().manifest();
        report.missing = missing;

        LinkageReport.Summary summary = report.summary;
        summary.totalMissing = missing.size();
        Map<String, Integer> byCategory = new java.util.TreeMap<>();
        Map<String, Integer> byMod = new java.util.TreeMap<>();
        for (LinkageReport.Missing m : missing) {
            byCategory.merge(m.category, 1, Integer::sum);
            byMod.merge(m.mod, 1, Integer::sum);
        }
        summary.byCategory = byCategory;
        summary.byMod = byMod;
        return report;
    }

    // ------------------------------------------------------------------ runtime index

    private void addRuntimeEntry(Path path) throws IOException {
        if (Files.isDirectory(path)) {
            runtimeEntryLabels.add(path.toString());
            // Walk recursively: a Minecraft "libraries" directory stores jars several levels deep
            // (group/artifact/version/*.jar), while a class root holds .class files directly.
            Files.walkFileTree(path, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    String name = file.getFileName().toString();
                    if (name.endsWith(".class")) {
                        loadClassFile(file);
                    } else if (name.endsWith(".jar")) {
                        try {
                            loadJar(file);
                        } catch (IOException ignored) {
                            // unreadable jar in a runtime directory: skip rather than abort
                        }
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
        } else {
            runtimeEntryLabels.add(path.toString());
            loadJar(path);
        }
    }

    private void loadJar(Path jar) throws IOException {
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            EnumerationProxy en = new EnumerationProxy(zip.entries());
            while (en.hasMore()) {
                ZipEntry entry = en.next();
                if (skippedEntry(entry.getName())) {
                    continue;
                }
                try (InputStream in = zip.getInputStream(entry)) {
                    ClassNode node = parseClass(in);
                    if (node != null && node.name != null) {
                        runtimeClasses.putIfAbsent(node.name, node);
                    }
                }
            }
        }
    }

    private void loadClassFile(Path file) {
        try (InputStream in = Files.newInputStream(file)) {
            ClassNode node = parseClass(in);
            if (node != null && node.name != null) {
                runtimeClasses.putIfAbsent(node.name, node);
            }
        } catch (IOException ignored) {
            // Unreadable class file in a class root: skip rather than abort the audit.
        }
    }

    private static ClassNode parseClass(InputStream in) throws IOException {
        ClassReader reader = new ClassReader(in);
        ClassNode node = new ClassNode();
        reader.accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return node;
    }

    // ------------------------------------------------------------------ mod scanning

    private ModRefs scanMod(Path mod) throws IOException {
        ModRefs refs = new ModRefs();
        if (Files.isDirectory(mod)) {
            Files.walkFileTree(mod, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    if (file.getFileName().toString().endsWith(".class")) {
                        try (InputStream in = Files.newInputStream(file)) {
                            registerAndCollect(parseClass(in), refs);
                        } catch (IOException ignored) {
                            // skip unreadable class
                        }
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
            return refs;
        }
        try (ZipFile zip = new ZipFile(mod.toFile())) {
            EnumerationProxy en = new EnumerationProxy(zip.entries());
            while (en.hasMore()) {
                ZipEntry entry = en.next();
                if (skippedEntry(entry.getName())) {
                    continue;
                }
                try (InputStream in = zip.getInputStream(entry)) {
                    registerAndCollect(parseClass(in), refs);
                }
            }
        }
        return refs;
    }

    /** Registers the parsed node into the runtime index (cross-mod resolution) and collects refs. */
    private void registerAndCollect(ClassNode node, ModRefs refs) {
        if (node == null || node.name == null) {
            return;
        }
        runtimeClasses.putIfAbsent(node.name, node);
        collect(node, refs);
    }

    // ------------------------------------------------------------------ reference collection

    private void collect(ClassNode cn, ModRefs refs) {
        String source = cn.name;
        if (cn.superName != null) {
            refs.addClass(normalize(cn.superName), source);
        }
        if (cn.interfaces != null) {
            for (String iface : cn.interfaces) {
                refs.addClass(normalize(iface), source);
            }
        }
        if (cn.fields != null) {
            for (FieldNode field : cn.fields) {
                addType(refs, Type.getType(field.desc), source);
                addSignature(refs, field.signature, source);
            }
        }
        if (cn.methods == null) {
            return;
        }
        for (MethodNode method : cn.methods) {
            for (Type arg : Type.getArgumentTypes(method.desc)) {
                addType(refs, arg, source);
            }
            addType(refs, Type.getReturnType(method.desc), source);
            addSignature(refs, method.signature, source);
            if (method.instructions == null) {
                continue;
            }
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                switch (insn) {
                    case TypeInsnNode typeInsn -> refs.addClass(normalize(typeInsn.desc), source);
                    case MethodInsnNode methodInsn -> {
                        String owner = normalize(methodInsn.owner);
                        refs.addClass(owner, source);
                        refs.addMember(new MemberRef(owner, methodInsn.name, methodInsn.desc, "method"), source);
                    }
                    case FieldInsnNode fieldInsn -> {
                        String owner = normalize(fieldInsn.owner);
                        refs.addClass(owner, source);
                        refs.addMember(new MemberRef(owner, fieldInsn.name, fieldInsn.desc, "field"), source);
                    }
                    case LdcInsnNode ldc -> collectLdc(ldc.cst, refs, source);
                    case InvokeDynamicInsnNode indy -> {
                        collectHandle(indy.bsm, refs, source);
                        for (Object arg : indy.bsmArgs) {
                            if (arg instanceof Handle handle) {
                                collectHandle(handle, refs, source);
                            }
                        }
                    }
                    default -> {
                        // no symbol reference
                    }
                }
            }
            if (method.tryCatchBlocks != null) {
                for (TryCatchBlockNode catchBlock : method.tryCatchBlocks) {
                    if (catchBlock.type != null) {
                        refs.addClass(normalize(catchBlock.type), source);
                    }
                }
            }
        }
    }

    private void collectHandle(Handle handle, ModRefs refs, String source) {
        if (handle == null) {
            return;
        }
        String owner = normalize(handle.getOwner());
        refs.addClass(owner, source);
        boolean isField = handle.getTag() == Opcodes.H_GETFIELD || handle.getTag() == Opcodes.H_PUTFIELD;
        refs.addMember(new MemberRef(owner, handle.getName(), handle.getDesc(), isField ? "field" : "method"), source);
    }

    private void collectLdc(Object cst, ModRefs refs, String source) {
        if (cst instanceof Type type) {
            refs.addClass(normalize(type.getInternalName()), source);
        } else if (cst instanceof Handle handle) {
            collectHandle(handle, refs, source);
        } else if (cst instanceof ConstantDynamic dynamic) {
            collectHandle(dynamic.getBootstrapMethod(), refs, source);
            for (int i = 0; i < dynamic.getBootstrapMethodArgumentCount(); i++) {
                Object arg = dynamic.getBootstrapMethodArgument(i);
                if (arg instanceof Handle handle) {
                    collectHandle(handle, refs, source);
                }
            }
        }
    }

    private static void addType(ModRefs refs, Type type, String source) {
        if (type == null) {
            return;
        }
        if (type.getSort() == Type.ARRAY) {
            addType(refs, type.getElementType(), source);
            return;
        }
        if (type.getSort() == Type.OBJECT) {
            refs.addClass(type.getInternalName(), source);
        }
    }

    private static void addSignature(ModRefs refs, String signature, String source) {
        if (signature == null) {
            return;
        }
        new SignatureReader(signature).accept(new SignatureVisitor(Opcodes.ASM9) {
            @Override
            public void visitClassType(String name) {
                refs.addClass(name, source);
            }
        });
    }

    // ------------------------------------------------------------------ resolution

    private void resolveMod(String modName, ModRefs refs, List<LinkageReport.Missing> missing) {
        for (Map.Entry<String, Set<String>> entry : refs.classRefs.entrySet()) {
            String owner = entry.getKey();
            if (excluded(owner)) {
                continue;
            }
            if (!runtimeClasses.containsKey(owner)) {
                addMissing(missing, modName, "class", owner, null, null, entry.getValue());
            }
        }
        for (Map.Entry<MemberRef, Set<String>> entry : refs.memberRefs.entrySet()) {
            MemberRef ref = entry.getKey();
            if (excluded(ref.owner)) {
                continue;
            }
            if (ref.kind.equals("method") && OBJECT_METHODS.contains(ref.name)) {
                continue;
            }
            ClassNode node = runtimeClasses.get(ref.owner);
            if (node == null) {
                // Owner class already reported as missing; avoid duplicate member noise.
                continue;
            }
            if (!memberExists(node, ref)) {
                addMissing(missing, modName, ref.kind, ref.owner, ref.name, ref.desc, entry.getValue());
            }
        }
    }

    private boolean memberExists(ClassNode start, MemberRef ref) {
        boolean vanillaMemberCheckSkipped = !includeVanillaMembers && start.name.startsWith("net/minecraft/");
        Deque<String> queue = new ArrayDeque<>();
        Set<String> visited = new HashSet<>();
        queue.add(start.name);
        while (!queue.isEmpty()) {
            String current = queue.poll();
            if (!visited.add(current)) {
                continue;
            }
            ClassNode node = runtimeClasses.get(current);
            if (node == null) {
                // Parent not indexed. JDK classes (java/lang/Object, java/lang/Enum, ...) are never on the
                // audited classpath; only a small allowlist of methods inherited from them is treated
                // as resolved (Enum.name(), Object.toString(), ...). Everything else skips this branch.
                if (current.startsWith("java/") || current.startsWith("jdk/") || current.startsWith("sun/")
                        || current.startsWith("javax/")) {
                    if (ref.kind.equals("method") && JDK_INHERITED_METHODS.contains(ref.name)) {
                        return true;
                    }
                }
                continue;
            }
            if (current.startsWith("java/") || current.startsWith("jdk/") || current.startsWith("sun/")) {
                continue;
            }
            if (vanillaMemberCheckSkipped) {
                continue;
            }
            if (ref.kind.equals("method")) {
                for (MethodNode method : node.methods) {
                    if (method.name.equals(ref.name) && method.desc.equals(ref.desc)) {
                        return true;
                    }
                }
            } else {
                for (FieldNode field : node.fields) {
                    if (field.name.equals(ref.name) && field.desc.equals(ref.desc)) {
                        return true;
                    }
                }
            }
            if (node.superName != null) {
                queue.add(node.superName);
            }
            if (node.interfaces != null) {
                queue.addAll(node.interfaces);
            }
        }
        return false;
    }

    private void addMissing(List<LinkageReport.Missing> missing, String mod, String kind, String owner,
                            String name, String desc, Set<String> referencedBy) {
        LinkageReport.Missing entry = new LinkageReport.Missing();
        entry.mod = mod;
        entry.kind = kind;
        entry.owner = owner;
        entry.name = name;
        entry.desc = desc;
        entry.category = categoryFor(owner);
        entry.attribution = attributionFor(owner);
        // Reconcile with the declarative kernel-patch rule set: a vanilla member that a declared
        // PatchRule injects at runtime is covered, not an open gap (forge-block plan §4.3).
        dev.puzzle.kernel.patch.PatchRules.ruleProviding(kind, owner, name, desc).ifPresent(rule -> {
            entry.category = "patch-rule-covered";
            entry.rule = rule.coordinate();
        });
        Set<String> dotted = new TreeSet<>();
        for (String ref : referencedBy) {
            dotted.add(ref == null ? null : ref.replace('/', '.'));
        }
        entry.referencedBy = new ArrayList<>(dotted);
        missing.add(entry);
    }

    // ------------------------------------------------------------------ classification

    static boolean excluded(String owner) {
        if (owner == null || owner.isEmpty()) {
            return true;
        }
        return owner.startsWith("java/")
                || owner.startsWith("jdk/")
                || owner.startsWith("sun/")
                || owner.startsWith("javax/")
                || owner.startsWith("org/w3c/")
                || owner.startsWith("org/xml/")
                || owner.startsWith("org/ietf/")
                || owner.startsWith("org/objectweb/asm/");
    }

    static String categoryFor(String owner) {
        if (owner.startsWith("net/minecraft/")) {
            return "patch-rule";
        }
        if (owner.startsWith("net/minecraftforge/") || owner.startsWith("net/neoforged/") || owner.startsWith("net/fabricmc/")) {
            return "shim";
        }
        return "unsupported";
    }

    static String attributionFor(String owner) {
        if (owner.startsWith("net/minecraft/")) {
            return "minecraft vanilla (net.minecraft)";
        }
        if (owner.startsWith("net/minecraftforge/")) {
            return "platform API (MinecraftForge)";
        }
        if (owner.startsWith("net/neoforged/")) {
            return "platform API (NeoForge)";
        }
        if (owner.startsWith("net/fabricmc/")) {
            return "platform API (Fabric)";
        }
        int slash = owner.indexOf('/');
        String pkg = slash > 0 ? owner.substring(0, slash) : owner;
        return "third-party library or other mod (" + pkg + ")";
    }

    // ------------------------------------------------------------------ helpers

    static String normalize(String internal) {
        if (internal == null || internal.isEmpty()) {
            return internal;
        }
        if (internal.charAt(0) == '[') {
            Type type = Type.getType(internal);
            if (type.getSort() == Type.ARRAY) {
                Type element = type.getElementType();
                return element.getSort() == Type.OBJECT ? element.getInternalName() : null;
            }
            return null;
        }
        return internal;
    }

    private static boolean skippedEntry(String name) {
        if (name == null) {
            return true;
        }
        if (name.endsWith("module-info.class")) {
            return true;
        }
        if (name.startsWith("META-INF/versions/")) {
            return true;
        }
        return !name.endsWith(".class");
    }

    /** Methods inherited from {@link Object} / {@link Enum}; always resolvable without a runtime member lookup. */
    private static final Set<String> OBJECT_METHODS = Set.of(
            "equals", "hashCode", "toString", "getClass", "notify", "notifyAll", "wait", "clone", "finalize", "ordinal");

    /** Methods inherited from unindexed JDK superclasses (Object / Enum / Comparable / Record). */
    private static final Set<String> JDK_INHERITED_METHODS = Set.of(
            "equals", "hashCode", "toString", "getClass", "notify", "notifyAll", "wait", "clone", "finalize",
            "ordinal", "name", "compareTo");

    private static final Comparator<LinkageReport.Missing> MISSING_ORDER = Comparator
            .comparing((LinkageReport.Missing m) -> m.mod)
            .thenComparing(m -> m.kind)
            .thenComparing(m -> m.owner, Comparator.nullsFirst(Comparator.naturalOrder()))
            .thenComparing(m -> m.name, Comparator.nullsFirst(Comparator.naturalOrder()))
            .thenComparing(m -> m.desc, Comparator.nullsFirst(Comparator.naturalOrder()));

    // ------------------------------------------------------------------ internal models

    /** Collected references for one mod. */
    private static final class ModRefs {
        final Map<String, Set<String>> classRefs = new HashMap<>();
        final Map<MemberRef, Set<String>> memberRefs = new HashMap<>();

        void addClass(String owner, String source) {
            if (owner == null) {
                return;
            }
            classRefs.computeIfAbsent(owner, k -> new TreeSet<>()).add(source);
        }

        void addMember(MemberRef ref, String source) {
            if (ref.owner == null) {
                return;
            }
            memberRefs.computeIfAbsent(ref, k -> new HashSet<>()).add(source);
        }
    }

    /** A resolved member reference (method or field). */
    static final class MemberRef {
        final String owner;
        final String name;
        final String desc;
        final String kind;

        MemberRef(String owner, String name, String desc, String kind) {
            this.owner = owner;
            this.name = name;
            this.desc = desc;
            this.kind = kind;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof MemberRef other)) {
                return false;
            }
            return java.util.Objects.equals(owner, other.owner)
                    && java.util.Objects.equals(name, other.name)
                    && java.util.Objects.equals(desc, other.desc)
                    && java.util.Objects.equals(kind, other.kind);
        }

        @Override
        public int hashCode() {
            return java.util.Objects.hash(owner, name, desc, kind);
        }
    }

    /** Thin wrapper so {@link java.util.Enumeration} use does not rely on removed APIs. */
    private static final class EnumerationProxy {
        private final java.util.Enumeration<? extends ZipEntry> delegate;

        EnumerationProxy(java.util.Enumeration<? extends ZipEntry> delegate) {
            this.delegate = delegate;
        }

        boolean hasMore() {
            return delegate.hasMoreElements();
        }

        ZipEntry next() {
            return delegate.nextElement();
        }
    }
}
