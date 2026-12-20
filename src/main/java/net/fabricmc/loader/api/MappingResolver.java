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
package net.fabricmc.loader.api;

/** Mapping resolver: Puzzle runs on Mojmap, so names usually need no remapping. */
public interface MappingResolver {

    String getCurrentNamespace();

    default String mapClassName(String namespace, String className) {
        return className;
    }

    default String mapMethodName(String namespace, String owner, String name, String descriptor) {
        return name;
    }

    default String mapFieldName(String namespace, String owner, String name, String descriptor) {
        return name;
    }
}
