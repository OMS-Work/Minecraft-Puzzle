/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.kernel;

import java.util.Objects;

/**
 * Everything a {@link ClassTransformer} may consult about the class being transformed.
 *
 * <p>Instances are immutable and cheap; the pipeline creates one per transform run. {@code className}
 * is dotted ({@code net.minecraft.server.Main}), matching {@code ClassLoader.findClass}.</p>
 *
 * @param className dotted binary name
 * @param loader    class loader that triggered the transform (may be null in standalone use)
 * @param side      logical side (CLIENT / DEDICATED_SERVER)
 * @param platform  platform id supplied by the active adapter (fabric / forge / neoforge / ...)
 * @param hierarchy loader-aware common-superclass resolver, never null
 */
public record TransformContext(String className, ClassLoader loader, TransformSide side,
                               String platform, HierarchyResolver hierarchy) {

    public TransformContext {
        Objects.requireNonNull(className, "className");
        Objects.requireNonNull(side, "side");
        if (platform == null || platform.isEmpty()) {
            platform = "unknown";
        }
        if (hierarchy == null) {
            hierarchy = HierarchyResolver.OBJECT_ONLY;
        }
    }

    /** Slash-separated internal name ({@code net/minecraft/server/Main}). */
    public String internalName() {
        return className.replace('.', '/');
    }

    /** Context for a plain class load using the properties published by the bootstrapper. */
    public static TransformContext current(String className, ClassLoader loader) {
        return new TransformContext(className, loader, TransformSide.current(),
                System.getProperty("puzzle.platform", "unknown"), HierarchyResolver.OBJECT_ONLY);
    }

    public TransformContext withHierarchy(HierarchyResolver resolver) {
        return new TransformContext(className, loader, side, platform, resolver);
    }
}