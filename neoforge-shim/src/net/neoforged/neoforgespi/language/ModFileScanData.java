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
