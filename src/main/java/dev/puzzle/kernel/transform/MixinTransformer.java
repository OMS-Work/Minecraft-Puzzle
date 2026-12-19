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

import dev.puzzle.kernel.ClassTransformer;
import dev.puzzle.kernel.mixin.IMixinEngine;
import dev.puzzle.kernel.mixin.MixinEngines;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;

import java.util.function.Supplier;

/**
 * Delegates to the Mixin engine selected through {@link MixinEngines}: the default binds the
 * vendored upstream sponge-mixin transformer; {@code -Dpuzzle.mixin.engine=self} (aliases
 * {@code legacy} / {@code experimental} / {@code puzzle}) falls back to the legacy
 * {@code dev.puzzle.mixin} orchestration layer. The transformer is installed after the loader is
 * constructed, so it is read through a supplier. A broken foreign mixin must not take the whole
 * game down: on failure the class is loaded untransformed.
 *
 * <p>Mixin's accessor/invoker generation can emit method bodies without recomputing {@code max_stack}
 * (observed as {@code VerifyError: Operand stack overflow} in {@code @Invoker} mixins such as
 * Cobblemon's {@code BooleanRuleInvoker}). We therefore re-serialise every transformed class through
 * ASM with {@link ClassWriter#COMPUTE_MAXS} so stack/heap limits always match the emitted code.</p>
 */
public final class MixinTransformer implements ClassTransformer {

    @Override
    public dev.puzzle.kernel.TransformStage stage() {
        return dev.puzzle.kernel.TransformStage.MIXIN;
    }

    @Override
    public String owner() {
        return "kernel:mixin";
    }

    private final ClassLoader loader;

    /**
     * Guards against re-entrant transformation. Mixin prepares its configs lazily on the first
     * transformed class; that preparation loads mixin support classes through the same loader,
     * which would call back into this transformer while the processor lock is held. Returning the
     * original bytes for the nested call keeps preparation consistent instead of aborting it.
     */
    private static final ThreadLocal<Boolean> IN_TRANSFORM = ThreadLocal.withInitial(() -> false);

    public MixinTransformer(Supplier<IMixinTransformer> transformer) {
        this(transformer, null);
    }

    public MixinTransformer(Supplier<IMixinTransformer> transformer, ClassLoader loader) {
        this.loader = loader;
        // Hand the loader-bound supplier to the kernel selector so the upstream adapter sees the
        // same active transformer the boot path installed; MixinEngines falls back to its own
        // legacy reflective binding when no supplier is supplied.
        MixinEngines.bindTransformer(transformer);
    }

    /** Resolves the active engine through the kernel selector (cached by {@link MixinEngines}). */
    private static IMixinEngine engine() {
        return MixinEngines.engine();
    }

    @Override
    public boolean appliesTo(String name) {
        // Accessor/invoker mixin interfaces are eagerly rewritten by StaticAccessorCompat (via
        // StaticAccessorBridge reflection), because the Mixin engine's own accessor/invoker
        // generation fails to resolve the target method under Puzzle's classloader (returns null).
        // Letting both run produces a double rewrite whose second (Mixin) result is broken, so we
        // skip them here and leave them to StaticAccessorCompat.
        return !Boolean.getBoolean("puzzle.mixins.bypass")
                && engine().available()
                && !name.startsWith("org.spongepowered.")
                && !name.endsWith("Accessor")
                && !name.endsWith("Invoker");
    }

    @Override
    public byte[] transform(String name, byte[] bytes) {
        IMixinEngine engine = engine();
        if (!engine.isEnabled()) {
            return bytes;
        }
        if (IN_TRANSFORM.get()) {
            return bytes;
        }
        IN_TRANSFORM.set(true);
        try {
            if (dev.puzzle.api.Puzzle.getLoader() != null) {
                dev.puzzle.mixin.MixinEngine.ensureSelected();
            }
            if (Boolean.getBoolean("puzzle.debug.mixinnames") && name.startsWith("net.minecraft") && Math.random() < 0.01) {
                System.out.println("[Puzzle] mixin sees " + name);
            }
            long started = System.nanoTime();
            byte[] out = null;
            Throwable lastFailure = null;
            byte[] attemptBytes = bytes;
            boolean localsEnriched = false;
            try {
                for (int attempt = 0; attempt < 12; attempt++) {
                    try {
                        out = engine.transformClassBytes(name, attemptBytes);
                        lastFailure = null;
                        break;
                    } catch (Throwable failure) {
                        lastFailure = failure;
                        if (!localsEnriched
                                && dev.puzzle.mixin.LocalTableSynthesis.isMissingLocal(failure)) {
                            byte[] enriched = dev.puzzle.mixin.LocalTableSynthesis.enrich(attemptBytes);
                            if (!java.util.Arrays.equals(enriched, attemptBytes)) {
                                localsEnriched = true;
                                attemptBytes = enriched;
                                dev.puzzle.mixin.MixinEngine.resetErrorState();
                                dev.puzzle.mixin.MixinEngine.clearReentranceLock();
                                if (Boolean.getBoolean("puzzle.debug.mixin")) {
                                    System.out.println("[Puzzle] mixin locals synthesized for " + name
                                            + ", retrying failing mixin");
                                }
                                continue;
                            }
                        }
                        if (failure instanceof org.spongepowered.asm.mixin.transformer.throwables.ReEntrantTransformerError
                                && attempt == 0) {
                            dev.puzzle.mixin.MixinEngine.clearReentranceLock();
                            continue;
                        }
                        String[] culprit = dev.puzzle.mixin.MixinEngine.findFailingMixin(failure);
                        if (culprit != null
                                && dev.puzzle.mixin.MixinEngine.quarantineMixin(culprit[0], culprit[1])) {
                            dev.puzzle.mixin.MixinEngine.resetErrorState();
                            dev.puzzle.mixin.MixinEngine.clearReentranceLock();
                            StringBuilder detail = new StringBuilder();
                            for (Throwable cause = failure; cause != null && detail.length() < 500;
                                 cause = cause.getCause()) {
                                if (detail.length() > 0) {
                                    detail.append(" <- ");
                                }
                                detail.append(cause.getClass().getSimpleName()).append(": ")
                                        .append(cause.getMessage());
                            }
                            String reason = detail.toString().replace('\n', ' ');
                            if (reason.length() > 500) {
                                reason = reason.substring(0, 500);
                            }
                            System.out.println("[Puzzle] mixin skipped after apply failure: "
                                    + culprit[0] + ":" + culprit[1] + " (target " + name + ") reason=" + reason);
                            if (Boolean.getBoolean("puzzle.debug.mixin.stack")) {
                                failure.printStackTrace(System.out);
                            }
                            continue;
                        }
                        throw failure;
                    }
                }
            } finally {
                TRANSFORMED.increment();
                NANOS.add(System.nanoTime() - started);
                long done = TRANSFORMED.sum();
                if (done % 500 == 0 && Boolean.getBoolean("puzzle.debug.mixintime")) {
                    System.out.println("[Puzzle] mixin time: " + done + " classes, changed="
                            + CHANGED.sum() + ", total=" + (NANOS.sum() / 1_000_000) + "ms");
                }
            }
            if (lastFailure != null) {
                throw lastFailure;
            }
            long took = (System.nanoTime() - started) / 1_000_000;
            if (took > 2000) {
                System.out.println("[Puzzle] slow mixin transform: " + name + " took " + took + "ms");
            }
            if (!java.util.Arrays.equals(bytes, out)) {
                CHANGED.increment();
            }
            if (Boolean.getBoolean("puzzle.debug.mixin.verify")
                    && (name.contains("PlayerRenderer") || name.contains("AbstractClientPlayer")
                        || name.contains("LivingEntityRenderer") || name.contains("PlayerEntity"))) {
                System.out.println("[Puzzle] mixin verify " + name + " changed="
                        + !java.util.Arrays.equals(bytes, out) + " (" + bytes.length + " -> "
                        + (out == null ? -1 : out.length) + ")");
            }
            if (dev.puzzle.kernel.Diag.enabled("mixin") && !java.util.Arrays.equals(bytes, out)) {
                System.out.println("[Puzzle] mixin applied to " + name + " (" + bytes.length + " -> "
                        + out.length + ")");
            }
            if (out == null) {
                long failed = FAILED.sum() + 1; FAILED.increment();
                if (failed <= 5 || failed % 500 == 0) {
                    System.out.println("[Puzzle] mixin failed for " + name
                            + " (returning untransformed bytes, failures=" + failed + ")");
                }
                return bytes;
            }
            if (out == bytes) {
                // Nothing was mixed in: rewriting the class would only burn CPU (the world scenario
                // loads tens of thousands of model classes and this used to add minutes).
                return out;
            }
            String dump = System.getProperty("puzzle.debug.dump");
            if (dump != null && name.contains(dump)) {
                try {
                    java.nio.file.Path target = java.nio.file.Path.of("/tmp/mixindump",
                            name.replace('.', '/') + ".class");
                    java.nio.file.Files.createDirectories(target.getParent());
                    java.nio.file.Files.write(target, out);
                    System.out.println("[Puzzle] dumped " + name + " -> " + target);
                } catch (Throwable ignored) {
                }
            }
            return recomputeFrames(out);
        } catch (Throwable t) {
            dev.puzzle.mixin.MixinEngine.resetErrorState();
            dev.puzzle.mixin.MixinEngine.clearReentranceLock();
            dev.puzzle.mixin.MixinEngine.markMixinFailed(name);
            System.out.println("[Puzzle] mixin failed on " + name + ", loading untransformed: " + t);
            if (System.getProperty("puzzle.debug.mixin") != null) {
                Throwable cause = t.getCause();
                while (cause != null && cause != t) {
                    System.out.println("[Puzzle]   cause: " + cause);
                    cause = cause.getCause();
                }
            }
            if (Boolean.getBoolean("puzzle.debug.mixin.stack")) {
                t.printStackTrace(System.out);
            }
            return bytes;
        } finally {
            IN_TRANSFORM.set(false);
        }
    }

    private static final java.util.concurrent.atomic.LongAdder TRANSFORMED = new java.util.concurrent.atomic.LongAdder();
    private static final java.util.concurrent.atomic.LongAdder CHANGED = new java.util.concurrent.atomic.LongAdder();
    private static final java.util.concurrent.atomic.LongAdder FAILED = new java.util.concurrent.atomic.LongAdder();
    private static final java.util.concurrent.atomic.LongAdder NANOS = new java.util.concurrent.atomic.LongAdder();

    /**
     * Mixin can merge methods without StackMapTable frames (observed with interface default-method
     * handlers in RegistryMixin), which fails verification on Java 21. Recompute frames through the
     * game loader so the class hierarchy resolves without touching the system class loader.
     */
    private byte[] recomputeFrames(byte[] bytes) {
        try {
            org.objectweb.asm.tree.ClassNode node = new org.objectweb.asm.tree.ClassNode();
            new ClassReader(bytes).accept(node, 0);
            ClassWriter writer = loader == null
                    ? new ClassWriter(ClassWriter.COMPUTE_MAXS)
                    : new dev.puzzle.compat.FrameSafeWriter(bytes, loader);
            node.accept(writer);
            byte[] result = writer.toByteArray();
            if (System.getProperty("puzzle.debug.frames") != null) {
                System.out.println("[Puzzle] frames recomputed for " + node.name
                        + " (" + bytes.length + " -> " + result.length + ")");
            }
            return result;
        } catch (Throwable t) {
            if (System.getProperty("puzzle.debug.frames") != null) {
                System.out.println("[Puzzle] frame recompute failed for " + new org.objectweb.asm.ClassReader(bytes).getClassName() + ": " + t);
                t.printStackTrace(System.out);
            }
            return bytes;
        }
    }
}
