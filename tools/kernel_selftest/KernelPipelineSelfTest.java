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

import dev.puzzle.kernel.ClassTransformer;
import dev.puzzle.kernel.HierarchyResolver;
import dev.puzzle.kernel.TransformContext;
import dev.puzzle.kernel.TransformException;
import dev.puzzle.kernel.TransformPipeline;
import dev.puzzle.kernel.TransformSide;
import dev.puzzle.kernel.TransformStage;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * G2 pipeline-property self test (forge-block refactor plan §6): stage/priority ordering, conflict
 * detection, attribution, failure reporting, dump, idempotency, optional cache and context
 * propagation. Runs as a single-file source program:
 *
 * <pre>java -cp build/classes tools/kernel_selftest/KernelPipelineSelfTest.java</pre>
 */
public final class KernelPipelineSelfTest {

    private static int checks;
    private static int failures;

    public static void main(String[] args) throws Exception {
        Path dumpDir = Files.createTempDirectory("puzzle-transform-dump");
        System.setProperty("puzzle.dump.transform", dumpDir.toString());
        testOrdering();
        testConflicts();
        testAttributionAndIdempotency();
        testFailureAttribution();
        testDump(dumpDir);
        testCache();
        testContextAndNullSemantics();
        System.clearProperty("puzzle.dump.transform");
        System.clearProperty("puzzle.transform.cache");
        System.out.println("[selftest] kernel-pipeline checks=" + checks + " failures=" + failures);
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

    private static ClassTransformer transformer(String name, TransformStage stage, int priority, String owner,
                                                java.util.function.UnaryOperator<byte[]> body) {
        return new ClassTransformer() {
            @Override
            public TransformStage stage() {
                return stage;
            }

            @Override
            public int priority() {
                return priority;
            }

            @Override
            public String owner() {
                return owner;
            }

            @Override
            public String name() {
                return name;
            }

            @Override
            public boolean appliesTo(String cls) {
                return true;
            }

            @Override
            public byte[] transform(String cls, byte[] bytes) {
                return body.apply(bytes);
            }
        };
    }

    private static byte[] append(byte[] in, String marker) {
        byte[] tail = marker.getBytes(StandardCharsets.UTF_8);
        byte[] out = Arrays.copyOf(in, in.length + tail.length);
        System.arraycopy(tail, 0, out, in.length, tail.length);
        return out;
    }

    private static void testOrdering() {
        List<String> order = new ArrayList<>();
        List<ClassTransformer> list = List.of(
                transformer("post", TransformStage.POST, 0, "kernel", b -> { order.add("post"); return b; }),
                transformer("mixin", TransformStage.MIXIN, 0, "kernel", b -> { order.add("mixin"); return b; }),
                transformer("access", TransformStage.ACCESS, 0, "kernel", b -> { order.add("access"); return b; }),
                transformer("patch-b", TransformStage.PATCH, 10, "platform:forge", b -> { order.add("patch-b"); return b; }),
                transformer("patch-a", TransformStage.PATCH, -5, "compat:x", b -> { order.add("patch-a"); return b; }),
                transformer("remap", TransformStage.REMAP, 0, "kernel", b -> { order.add("remap"); return b; }));
        TransformPipeline pipeline = new TransformPipeline("order", list);
        pipeline.apply("test.Class", new byte[]{1});
        check(order.equals(List.of("remap", "patch-a", "patch-b", "access", "mixin", "post")),
                "stage/priority order was " + order);
        check(pipeline.entries().get(0).stage() == TransformStage.REMAP, "first entry is REMAP");
    }

    private static void testConflicts() {
        TransformPipeline clash = new TransformPipeline("clash", List.of(
                transformer("one", TransformStage.PATCH, 7, "platform:forge", b -> b),
                transformer("two", TransformStage.PATCH, 7, "mod:create", b -> b)));
        check(!clash.conflicts().isEmpty(), "equal explicit priority across owners is a conflict");
        TransformPipeline duplicateName = new TransformPipeline("dup", List.of(
                transformer("same", TransformStage.POST, 0, "a", b -> b),
                transformer("same", TransformStage.POST, 0, "b", b -> b)));
        check(!duplicateName.conflicts().isEmpty(), "duplicate name in one stage is a conflict");
        TransformPipeline legacy = new TransformPipeline("legacy", List.of(
                transformer("p1", TransformStage.PATCH, 0, "compat:p1", b -> b),
                transformer("p2", TransformStage.PATCH, 0, "compat:p2", b -> b)));
        check(legacy.conflicts().isEmpty(), "default priority-0 compat tier has no conflicts");
    }

    private static void testAttributionAndIdempotency() {
        TransformPipeline pipeline = new TransformPipeline("attr", List.of(
                transformer("noop", TransformStage.PATCH, 0, "compat:noop", b -> b.clone()),
                transformer("append", TransformStage.PATCH, 0, "compat:append", b -> append(b, "+x")),
                transformer("post", TransformStage.POST, 0, "kernel:post", b -> b.clone())));
        byte[] in = "class".getBytes(StandardCharsets.UTF_8);
        byte[] first = pipeline.apply("demo.Target", in);
        byte[] second = pipeline.apply("demo.Target", in);
        check(Arrays.equals(first, second), "idempotent: two applies of same input are equal");
        check(new String(first, StandardCharsets.UTF_8).equals("class+x"), "transform output chained");
        List<TransformPipeline.Step> steps = pipeline.attributionOf("demo.Target");
        check(steps.size() == 1, "attribution records only changed steps by default, got " + steps.size());
        check(steps.get(0).changed() && steps.get(0).owner().equals("compat:append"), "append step changed");
        check(steps.get(0).beforeSha().equals(TransformPipeline.sha256(in)), "before sha recorded");
        check(steps.get(0).afterSha().equals(TransformPipeline.sha256(first)), "after sha recorded");
        check(pipeline.attributionOf("never.Touched").isEmpty(), "untouched class has no attribution");

        // Verbose mode (-Dpuzzle.debug.transform=true) records no-op steps too.
        System.setProperty("puzzle.debug.transform", "true");
        try {
            pipeline.apply("demo.Verbose", in);
            List<TransformPipeline.Step> verbose = pipeline.attributionOf("demo.Verbose");
            check(verbose.size() == 3, "verbose attribution records all applied steps, got " + verbose.size());
            check(!verbose.get(0).changed() && verbose.get(0).transformer().equals("noop"), "noop step unchanged");
            check(verbose.get(1).changed() && !verbose.get(2).changed(), "append changed, post clone unchanged");
        } finally {
            System.clearProperty("puzzle.debug.transform");
        }
    }

    private static void testFailureAttribution() {
        TransformPipeline pipeline = new TransformPipeline("boom", List.of(
                transformer("good", TransformStage.PATCH, 0, "compat:good", b -> b),
                transformer("bad", TransformStage.PATCH, 1, "platform:forge",
                        b -> { throw new IllegalStateException("synthetic failure"); })));
        TransformException caught = null;
        try {
            pipeline.apply("demo.Broken", new byte[]{1, 2, 3});
        } catch (TransformException expected) {
            caught = expected;
        }
        check(caught != null, "failing transformer raises TransformException");
        if (caught != null) {
            check(caught.transformer().equals("bad"), "exception names failing transformer");
            check(caught.owner().equals("platform:forge"), "exception names failing owner");
            check(caught.report().contains("FAILED"), "report marks the failed step");
            check(caught.report().contains("synthetic failure"), "report carries root cause");
            check(caught.report().contains("pipeline=boom"), "report carries pipeline id");
        }
        List<TransformPipeline.Step> steps = pipeline.attributionOf("demo.Broken");
        check(!steps.isEmpty() && steps.get(steps.size() - 1).failed(), "attribution stores failed step");
    }

    private static void testDump(Path dumpDir) {
        TransformPipeline pipeline = new TransformPipeline("dump", List.of(
                transformer("append", TransformStage.PATCH, 0, "compat:append", b -> append(b, "+d"))));
        byte[] in = "d".getBytes(StandardCharsets.UTF_8);
        byte[] out = pipeline.apply("demo.Dumped", in);
        Path dir = dumpDir.resolve("demo/Dumped");
        boolean hasIn = Files.isRegularFile(dir.resolve("00-PATCH-compat_append-append.in.class"));
        boolean hasOut = Files.isRegularFile(dir.resolve("00-PATCH-compat_append-append.out.class"));
        check(hasIn && hasOut, "dump writes before/after class files under " + dir);
        try {
            byte[] dumpedOut = Files.readAllBytes(dir.resolve("00-PATCH-compat_append-append.out.class"));
            check(Arrays.equals(out, dumpedOut), "dumped out bytes equal pipeline result");
        } catch (Exception e) {
            check(false, "dump readable: " + e);
        }
        pipeline.dumpFailed("demo.Dumped", out);
        check(Files.isRegularFile(dumpDir.resolve("failed/demo/Dumped.class")), "dumpFailed writes failed class");
    }

    private static void testCache() {
        System.setProperty("puzzle.transform.cache", "true");
        AtomicInteger invocations = new AtomicInteger();
        TransformPipeline pipeline = new TransformPipeline("cache", List.of(
                transformer("count", TransformStage.PATCH, 0, "compat:count", b -> {
                    invocations.incrementAndGet();
                    return append(b, "+c");
                })));
        byte[] in = new byte[]{9, 9};
        byte[] first = pipeline.apply("demo.Cached", in);
        byte[] second = pipeline.apply("demo.Cached", in);
        check(invocations.get() == 1, "cache hit avoids second transformer run, got " + invocations.get());
        check(Arrays.equals(first, second) && first != second, "cached result equal and defensive copy");
        pipeline.apply("demo.Cached", new byte[]{8, 8});
        check(invocations.get() == 2, "different input bytes bypass cache");
        System.clearProperty("puzzle.transform.cache");
    }

    private static void testContextAndNullSemantics() {
        TransformContext[] seen = new TransformContext[1];
        TransformPipeline pipeline = new TransformPipeline("ctx", List.of(new ClassTransformer() {
            @Override
            public boolean appliesTo(String cls) {
                return true;
            }

            @Override
            public byte[] transform(String cls, byte[] bytes) {
                return bytes;
            }

            @Override
            public byte[] transform(TransformContext ctx, byte[] bytes) {
                seen[0] = ctx;
                return bytes;
            }
        }));
        TransformContext ctx = new TransformContext("demo.Ctx", null, TransformSide.CLIENT, "forge",
                (a, b) -> "java/lang/Object");
        pipeline.apply(ctx, new byte[]{1});
        check(seen[0] == ctx, "context-aware transform receives the supplied context");
        check(seen[0].internalName().equals("demo/Ctx"), "internalName uses slashes");
        check(seen[0].side() == TransformSide.CLIENT && seen[0].platform().equals("forge"), "side/platform carried");

        TransformPipeline dropper = new TransformPipeline("drop", List.of(
                transformer("drop", TransformStage.PATCH, 0, "compat:drop", b -> null),
                transformer("after", TransformStage.PATCH, 1, "compat:after", b -> { throw new AssertionError("must not run"); })));
        check(dropper.apply("demo.Drop", new byte[]{1}) == null, "null return stops the pipeline");
        check(dropper.attributionOf("demo.Drop").size() == 1, "drop step recorded once");
        check(new TransformPipeline("empty", List.of()).apply("demo.Empty", new byte[]{5})[0] == 5,
                "empty pipeline is pass-through");
        check(TransformSide.fromProperty("client") == TransformSide.CLIENT
                && TransformSide.fromProperty("server") == TransformSide.DEDICATED_SERVER
                && TransformSide.fromProperty(null) == TransformSide.DEDICATED_SERVER, "side property mapping");
        check(HierarchyResolver.OBJECT_ONLY.commonSuperClass("a/B", "c/D").equals("java/lang/Object"),
                "default hierarchy resolver is conservative");
    }
}
