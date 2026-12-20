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
package cpw.mods.modlauncher.api;

import java.util.Objects;
import java.util.Set;

/** Minimal ModLauncher transformer contract for NeoForge coremod compatibility. */
public interface ITransformer<T> {

    String[] DEFAULT_LABEL = {"default"};

    T transform(T input, ITransformerVotingContext context);

    TransformerVoteResult castVote(ITransformerVotingContext context);

    Set<Target> targets();

    default String[] labels() {
        return DEFAULT_LABEL;
    }

    enum TargetType {
        CLASS,
        METHOD,
        FIELD,
        PRE_CLASS
    }

    record Target(String className, String elementName, String elementDescriptor, TargetType targetType) {
        public Target {
            Objects.requireNonNull(className, "Class Name cannot be null");
            Objects.requireNonNull(elementName, "Element Name cannot be null");
            Objects.requireNonNull(elementDescriptor, "Element Descriptor cannot be null");
            Objects.requireNonNull(targetType, "Target Type cannot be null");
        }

        public static Target targetClass(String className) {
            return new Target(className, "", "", TargetType.CLASS);
        }

        public static Target targetPreClass(String className) {
            return new Target(className, "", "", TargetType.PRE_CLASS);
        }

        public static Target targetMethod(String className, String methodName, String methodDescriptor) {
            return new Target(className, methodName, methodDescriptor, TargetType.METHOD);
        }

        public static Target targetField(String className, String fieldName) {
            return new Target(className, fieldName, "", TargetType.FIELD);
        }

        public String getClassName() {
            return className;
        }

        public String getElementName() {
            return elementName;
        }

        public String getElementDescriptor() {
            return elementDescriptor;
        }

        public TargetType getTargetType() {
            return targetType;
        }
    }
}