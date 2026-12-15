/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.kernel.transform;

import dev.puzzle.kernel.ClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;

import java.util.function.Supplier;

/**
 * Delegates to the Mixin {@link IMixinTransformer}. The transformer is installed after the loader
 * is constructed, so it is read through a supplier. A broken foreign mixin must not take the whole
 * game down: on failure the class is loaded untransformed.
 *
 * <p>Mixin's accessor/invoker generation can emit method bodies without recomputing {@code max_stack}
 * (observed as {@code VerifyError: Operand stack overflow} in {@code @Invoker} mixins such as
 * Cobblemon's {@code BooleanRuleInvoker}). We therefore re-serialise every transformed class through
 * ASM with {@link ClassWriter#COMPUTE_MAXS} so stack/heap limits always match the emitted code.</p>
 */
public final class MixinTransformer implements ClassTransformer {

    private final Supplier<IMixinTransformer> transformer;

    /**
     * Guards against re-entrant transformation. Mixin prepares its configs lazily on the first
     * transformed class; that preparation loads mixin support classes through the same loader,
     * which would call back into this transformer while the processor lock is held. Returning the
     * original bytes for the nested call keeps preparation consistent instead of aborting it.
     */
    private static final ThreadLocal<Boolean> IN_TRANSFORM = ThreadLocal.withInitial(() -> false);

    public MixinTransformer(Supplier<IMixinTransformer> transformer) {
        this.transformer = transformer;
    }

    @Override
    public boolean appliesTo(String name) {
        // Accessor/invoker mixin interfaces are eagerly rewritten by StaticAccessorCompat (via
        // StaticAccessorBridge reflection), because the Mixin engine's own accessor/invoker
        // generation fails to resolve the target method under Puzzle's classloader (returns null).
        // Letting both run produces a double rewrite whose second (Mixin) result is broken, so we
        // skip them here and leave them to StaticAccessorCompat.
        return !Boolean.getBoolean("puzzle.mixins.bypass")
                && transformer.get() != null
                && !name.startsWith("org.spongepowered.")
                && !name.endsWith("Accessor")
                && !name.endsWith("Invoker");
    }

    @Override
    public byte[] transform(String name, byte[] bytes) {
        IMixinTransformer mixin = transformer.get();
        if (!dev.puzzle.mixin.MixinSettings.enabled()) {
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
            byte[] out;
            try {
                out = mixin.transformClassBytes(name, name, bytes);
            } finally {
                TRANSFORMED.increment();
                NANOS.add(System.nanoTime() - started);
                long done = TRANSFORMED.sum();
                if (done % 500 == 0 && Boolean.getBoolean("puzzle.debug.mixintime")) {
                    System.out.println("[Puzzle] mixin time: " + done + " classes, changed="
                            + CHANGED.sum() + ", total=" + (NANOS.sum() / 1_000_000) + "ms");
                }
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
            return recomputeMaxs(out);
        } catch (Throwable t) {
            dev.puzzle.mixin.MixinEngine.resetErrorState();
            dev.puzzle.mixin.MixinEngine.clearReentranceLock();
            dev.puzzle.mixin.MixinEngine.recreateTransformer();
            if (t instanceof org.spongepowered.asm.mixin.transformer.throwables.ReEntrantTransformerError) {
                dev.puzzle.mixin.MixinEngine.clearReentranceLock();
                try {
                    byte[] retried = mixin.transformClassBytes(name, name, bytes);
                    if (retried != null && !java.util.Arrays.equals(bytes, retried)) {
                        CHANGED.increment();
                        System.out.println("[Puzzle] mixin re-entrance recovered on " + name);
                        return recomputeMaxs(retried);
                    }
                } catch (Throwable again) {
                    dev.puzzle.mixin.MixinEngine.clearReentranceLock();
                }
            }
            dev.puzzle.mixin.MixinEngine.markMixinFailed(name);
            System.out.println("[Puzzle] mixin failed on " + name + ", loading untransformed: " + t);
            return bytes;
        } finally {
            IN_TRANSFORM.set(false);
        }
    }

    private static final java.util.concurrent.atomic.LongAdder TRANSFORMED = new java.util.concurrent.atomic.LongAdder();
    private static final java.util.concurrent.atomic.LongAdder CHANGED = new java.util.concurrent.atomic.LongAdder();
    private static final java.util.concurrent.atomic.LongAdder FAILED = new java.util.concurrent.atomic.LongAdder();
    private static final java.util.concurrent.atomic.LongAdder NANOS = new java.util.concurrent.atomic.LongAdder();

    private static byte[] recomputeMaxs(byte[] bytes) {
        try {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            reader.accept(writer, 0);
            return writer.toByteArray();
        } catch (Throwable t) {
            return bytes;
        }
    }
}
