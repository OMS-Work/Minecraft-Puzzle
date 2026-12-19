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
