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

import dev.puzzle.kernel.mapping.HierarchyIndex;
import dev.puzzle.kernel.mapping.KernelRemapper;
import dev.puzzle.kernel.mapping.MappingLookup;
import dev.puzzle.kernel.mapping.MappingSet;
import dev.puzzle.kernel.mapping.MemberResolver;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Kernel mapping self test (forge-block refactor plan §6): namespace lookup, inheritance-aware
 * member resolution (superclass / interface / bridge-synthetic filter), idempotency, ordering
 * stability, concurrent remap and invokedynamic lambda SAM/Handle rewriting.
 *
 * <p>Uses programmatically composed ASM {@link ClassNode}s and a small synthetic mapping set; no
 * game jar is required. Runs as a single-file source program:</p>
 *
 * <pre>java -cp "build/classes;libs/*" tools/kernel_selftest/KernelMappingSelfTest.java</pre>
 */
public final class KernelMappingSelfTest {

    private static int checks;
    private static int failures;

    private KernelMappingSelfTest() {
    }

    public static void main(String[] args) throws Exception {
        testNamespaceLookup();
        testInheritanceResolution();
        testIdempotency();
        testOrderingStability();
        testConcurrentRemap();
        testInvokedynamicLambda();
        System.out.println("[selftest] kernel-mapping checks=" + checks + " failures=" + failures);
        if (failures > 0) {
            System.exit(1);
        }
    }

    private static void check(boolean condition, String label) {
        checks++;
        if (!condition) {
            failures++;
            System.out.println("[selftest] FAIL: " + label);
        }
    }

    // ---------------------------------------------------------------------------------- setup

    private static Path writeTiny(String... rows) throws Exception {
        Path dir = Files.createTempDirectory("puzzle-mapping-selftest");
        Path tiny = dir.resolve("test-intermediary-named.tiny");
        StringBuilder sb = new StringBuilder("tiny\t2\t0\tintermediary\tnamed\n");
        for (String row : rows) {
            sb.append(row).append('\n');
        }
        Files.writeString(tiny, sb.toString(), StandardCharsets.UTF_8);
        return tiny;
    }

    private static ClassNode classNode(String name, String superName, List<String> interfaces) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V1_8;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = name;
        node.superName = superName;
        node.interfaces = interfaces == null ? new ArrayList<>() : new ArrayList<>(interfaces);
        node.methods = new ArrayList<>();
        node.fields = new ArrayList<>();
        return node;
    }

    private static MethodNode methodNode(int access, String name, String desc) {
        return new MethodNode(access, name, desc, null, null);
    }

    private static byte[] toBytes(ClassNode node) {
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static ClassNode readNode(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        return node;
    }

    // ------------------------------------------------------------------ 1. lookup

    private static void testNamespaceLookup() throws Exception {
        Path tiny = writeTiny(
                "c\tnet/minecraft/class_123\tnet/minecraft/world/entity/Entity",
                "m\t()V\tmethod_1\tmapOne",
                "f\tI\tfield_1\tmapFieldOne",
                "m\t()V\tmethod_2\tmapTwo",
                "m\t()V\tmethod_3\tmapThree");
        MappingSet set = MappingSet.load(tiny, "intermediary", "named");
        check(set.namespaces().equals(List.of("intermediary", "named")), "namespace columns aligned");
        check("net/minecraft/world/entity/Entity".equals(set.mapClass("net/minecraft/class_123")),
                "class mapping lookup");
        check("net/minecraft/class_123".equals(set.reverseClass("net/minecraft/world/entity/Entity")),
                "reverse class lookup");
        MappingLookup lookup = MappingLookup.load(tiny);
        check("mapOne".equals(lookup.mapMethod("method_1")), "owner-less method lookup");
        check("mapFieldOne".equals(lookup.mapField("field_1")), "owner-less field lookup");
        check("mapTwo".equals(lookup.mapName("com/example/Owner", "method_2")), "owner+name method lookup");
        check("net/minecraft/world/entity/Entity".equals(lookup.mapClass("net/minecraft/class_123")),
                "lookup class mapping");
        check("()Lnet/minecraft/world/entity/Entity;".equals(
                        lookup.mapDescriptor("()Lnet/minecraft/class_123;")),
                "descriptor class mapping");
        MappingSet.MemberMapping member = set.findMember("net/minecraft/class_123", 'm', "method_2", "()V");
        check(member != null && "mapTwo".equals(member.targetName()), "exact member lookup");
    }

    // ------------------------------------------------- 2. inheritance-aware resolution

    private static void testInheritanceResolution() {
        // A declares the concrete method_1 and field_1.
        ClassNode a = classNode("com/example/A", "java/lang/Object", null);
        a.methods.add(methodNode(Opcodes.ACC_PUBLIC, "method_1", "()V"));
        a.fields.add(new FieldNode(Opcodes.ACC_PRIVATE, "field_1", "I", null, null));

        // B extends A: only a bridge/synthetic override of method_1 plus its own method_2.
        ClassNode b = classNode("com/example/B", "com/example/A", null);
        b.methods.add(methodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_BRIDGE | Opcodes.ACC_SYNTHETIC,
                "method_1", "()V"));
        b.methods.add(methodNode(Opcodes.ACC_PUBLIC, "method_2", "()V"));

        // Interface I declares method_3; C implements I.
        ClassNode i = classNode("com/example/I", "java/lang/Object", null);
        i.methods.add(methodNode(Opcodes.ACC_PUBLIC, "method_3", "()V"));
        ClassNode c = classNode("com/example/C", "java/lang/Object", List.of("com/example/I"));

        HierarchyIndex index = new HierarchyIndex();
        index.add(a);
        index.add(b);
        index.add(i);
        index.add(c);

        check(index.ancestors("com/example/B").contains("com/example/A"), "superclass ancestor chain");
        check(index.ancestors("com/example/C").contains("com/example/I"), "interface ancestor chain");

        HierarchyIndex.LocatedMethod methodFromB = index.findMethod("com/example/B", "method_1", "()V");
        check(methodFromB != null && "com/example/A".equals(methodFromB.declaringClass().name),
                "bridge/synthetic override filtered to concrete superclass declaration");
        check(methodFromB != null && !HierarchyIndex.isBridgeOrSynthetic(methodFromB.method().access),
                "resolved method is not bridge/synthetic");

        HierarchyIndex.LocatedField fieldFromB = index.findField("com/example/B", "field_1", "I");
        check(fieldFromB != null && "com/example/A".equals(fieldFromB.declaringClass().name),
                "inherited field resolved along superclass");

        HierarchyIndex.LocatedMethod methodFromC = index.findMethod("com/example/C", "method_3", "()V");
        check(methodFromC != null && "com/example/I".equals(methodFromC.declaringClass().name),
                "interface method resolved through ancestor interfaces");

        // Resolver mapping path: hierarchy first, then lookup with owner-less fallback.
        MappingLookup lookup = writeTinyUnchecked();
        MemberResolver resolver = new MemberResolver(index, lookup);
        MemberResolver.ResolvedMember resolved = resolver.resolveMethod("com/example/B", "method_1", "()V");
        check("com/example/A".equals(resolved.owner()), "resolver reports declaring owner");
        check("com/example/A".equals(resolved.inheritedFrom()), "resolver reports inherited-from class");
        check("mapOne".equals(resolved.mappedName()), "resolver maps inherited method name");
        MemberResolver.ResolvedMember field = resolver.resolveField("com/example/B", "field_1", "I");
        check("mapFieldOne".equals(field.mappedName()), "resolver maps inherited field name");
    }

    private static MappingLookup writeTinyUnchecked() {
        try {
            Path tiny = writeTiny(
                    "c\tnet/minecraft/class_1\tnet/minecraft/Example",
                    "m\t()V\tmethod_1\tmapOne",
                    "f\tI\tfield_1\tmapFieldOne",
                    "m\t()V\tmethod_2\tmapTwo",
                    "m\t()V\tmethod_3\tmapThree");
            return MappingLookup.load(tiny);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    // ---------------------------------------------------------------- 3. idempotency

    private static ClassNode syntheticTarget(MappingLookup lookup) {
        ClassNode node = classNode("com/example/Target", "java/lang/Object", null);
        node.fields.add(new FieldNode(Opcodes.ACC_PRIVATE, "field_2", "I", null, null));
        MethodNode method = methodNode(Opcodes.ACC_PUBLIC, "run", "()V");
        method.instructions.add(new LdcInsnNode("method_5"));
        method.instructions.add(new LdcInsnNode("field_2"));
        method.instructions.add(new LdcInsnNode("net/minecraft/class_123"));
        method.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, "com/example/Target", "field_2", "I"));
        method.instructions.add(new org.objectweb.asm.tree.InsnNode(Opcodes.RETURN));
        node.methods.add(method);
        return node;
    }

    private static void testIdempotency() throws Exception {
        Path tiny = writeTiny(
                "c\tnet/minecraft/class_123\tnet/minecraft/world/entity/Entity",
                "m\t()V\tmethod_5\tmapFive",
                "f\tI\tfield_2\tmapFieldTwo");
        MappingLookup lookup = MappingLookup.load(tiny);
        byte[] first = KernelRemapper.remap(toBytes(syntheticTarget(lookup)), lookup);
        byte[] second = KernelRemapper.remap(first, lookup);
        check(java.util.Arrays.equals(first, second), "remap is idempotent (two passes byte-identical)");

        ClassNode node = readNode(first);
        List<String> strings = new ArrayList<>();
        for (MethodNode method : node.methods) {
            for (var insn : method.instructions) {
                if (insn instanceof LdcInsnNode ldc && ldc.cst instanceof String s) {
                    strings.add(s);
                }
            }
        }
        check(strings.contains("mapFive"), "intermediary method string mapped");
        check(strings.contains("mapFieldTwo"), "intermediary field string mapped");
        check(strings.contains("net/minecraft/world/entity/Entity"), "intermediary class string mapped");
        check(!strings.contains("method_5") && !strings.contains("field_2"),
                "no intermediary names remain after remap");
    }

    // ------------------------------------------------------------- 4. ordering

    private static void testOrderingStability() throws Exception {
        Path tiny = writeTiny(
                "m\t()V\tmethod_5\tmapFive",
                "f\tI\tfield_2\tmapFieldTwo");
        MappingLookup lookup = MappingLookup.load(tiny);
        ClassNode node = syntheticTarget(lookup);
        List<String> expectedOrder = new ArrayList<>();
        for (MethodNode method : node.methods) {
            for (var insn : method.instructions) {
                expectedOrder.add(insn.getClass().getSimpleName());
            }
        }
        byte[] remapped = KernelRemapper.remap(toBytes(node), lookup);
        ClassNode after = readNode(remapped);
        List<String> actualOrder = new ArrayList<>();
        for (MethodNode method : after.methods) {
            for (var insn : method.instructions) {
                actualOrder.add(insn.getClass().getSimpleName());
            }
        }
        check(expectedOrder.equals(actualOrder), "instruction ordering preserved after remap");

        byte[] again = KernelRemapper.remap(remapped, lookup);
        check(java.util.Arrays.equals(remapped, again), "repeat remap keeps stable bytes");
    }

    // ------------------------------------------------------------- 5. concurrency

    private static void testConcurrentRemap() throws Exception {
        Path tiny = writeTiny(
                "c\tnet/minecraft/class_123\tnet/minecraft/world/entity/Entity",
                "m\t()V\tmethod_5\tmapFive",
                "f\tI\tfield_2\tmapFieldTwo");
        MappingLookup lookup = MappingLookup.load(tiny);
        byte[] baseline = KernelRemapper.remap(toBytes(syntheticTarget(lookup)), lookup);

        int threads = 8;
        int perThread = 16;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        AtomicInteger mismatches = new AtomicInteger();
        try {
            List<Callable<Boolean>> tasks = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                tasks.add(() -> {
                    for (int i = 0; i < perThread; i++) {
                        byte[] result = KernelRemapper.remap(toBytes(syntheticTarget(lookup)), lookup);
                        if (!java.util.Arrays.equals(result, baseline)) {
                            mismatches.incrementAndGet();
                            return false;
                        }
                    }
                    return true;
                });
            }
            List<Future<Boolean>> futures = pool.invokeAll(tasks);
            for (Future<Boolean> future : futures) {
                check(future.get(), "concurrent remap result matches baseline");
            }
        } finally {
            pool.shutdown();
        }
        check(mismatches.get() == 0, "no concurrent remap produced a divergent result");
    }

    // ------------------------------------------- 6. invokedynamic / lambda Handle

    private static void testInvokedynamicLambda() throws Exception {
        Path tiny = writeTiny(
                "c\tcom/example/Impl\tcom/example/RealImpl",
                "m\t()V\tmethod_88\tmapEightyEight",
                "m\t()V\tmethod_77\tmapSeventySeven");
        MappingLookup lookup = MappingLookup.load(tiny);

        ClassNode node = classNode("com/example/Caller", "java/lang/Object", null);
        MethodNode method = methodNode(Opcodes.ACC_PUBLIC, "makeLambda", "()V");

        Handle bsm = new Handle(Opcodes.H_INVOKESTATIC,
                "java/lang/invoke/LambdaMetafactory", "metafactory",
                "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;"
                        + "Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodHandle;Ljava/lang/invoke/MethodType;)"
                        + "Ljava/lang/invoke/CallSite;",
                false);
        Type samType = Type.getMethodType("()Lcom/example/Impl;");
        Handle impl = new Handle(Opcodes.H_INVOKEVIRTUAL, "com/example/Impl", "method_88", "()V", false);
        Type instType = Type.getMethodType("()Lcom/example/Impl;");
        InvokeDynamicInsnNode indy = new InvokeDynamicInsnNode("method_77", "()Lcom/example/Consumer;",
                bsm, new Object[]{samType, impl, instType});
        method.instructions.add(indy);
        method.instructions.add(new org.objectweb.asm.tree.InsnNode(Opcodes.RETURN));
        node.methods.add(method);

        byte[] remapped = KernelRemapper.remap(toBytes(node), lookup);
        ClassNode after = readNode(remapped);

        InvokeDynamicInsnNode result = null;
        for (MethodNode m : after.methods) {
            for (var insn : m.instructions) {
                if (insn instanceof InvokeDynamicInsnNode indyNode) {
                    result = indyNode;
                }
            }
        }
        check(result != null, "invokedynamic instruction preserved");
        if (result == null) {
            return;
        }
        check("mapSeventySeven".equals(result.name), "lambda SAM method name remapped");
        check("java/lang/invoke/LambdaMetafactory".equals(result.bsm.getOwner()),
                "bootstrap factory owner left untouched");
        Object implArg = result.bsmArgs[1];
        check(implArg instanceof Handle, "bootstrap argument keeps implementation Handle");
        if (implArg instanceof Handle remappedHandle) {
            check("com/example/RealImpl".equals(remappedHandle.getOwner()),
                    "implementation Handle owner remapped");
            check("mapEightyEight".equals(remappedHandle.getName()),
                    "implementation Handle name remapped");
            check("()V".equals(remappedHandle.getDesc()), "implementation Handle descriptor kept");
        }
        Object samArg = result.bsmArgs[0];
        check(samArg instanceof Type, "bootstrap argument keeps SAM MethodType");
        if (samArg instanceof Type samMapped) {
            check("()Lcom/example/RealImpl;".equals(samMapped.getDescriptor()),
                    "SAM MethodType descriptor remapped");
        }
    }
}
