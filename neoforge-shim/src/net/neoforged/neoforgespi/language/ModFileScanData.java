/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforgespi.language;

import org.objectweb.asm.Type;

import java.util.LinkedHashSet;
import java.util.Set;

/** Annotation scan results for a mod jar. */
public class ModFileScanData {

    private final Set<AnnotationData> annotations = new LinkedHashSet<>();

    public Set<AnnotationData> getAnnotations() {
        return annotations;
    }

    public void addAnnotation(AnnotationData data) {
        annotations.add(data);
    }

    public record AnnotationData(Type annotationType, java.lang.annotation.ElementType targetType,
                                 String memberName, Type clazz) {

        public java.util.Map<String, Object> annotationData() {
            return java.util.Map.of();
        }
    }
}
