/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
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
