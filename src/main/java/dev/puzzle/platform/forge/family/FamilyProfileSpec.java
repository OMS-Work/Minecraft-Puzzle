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
package dev.puzzle.platform.forge.family;

import java.util.Objects;

/**
 * 版本配置档描述（重构方案 §3.1 {@code platform-forge} / {@code platform-neoforge}）：
 * 把 Forge 系各版本线之间的差异（API 包名、加载器版本线、模组描述符文件名、事件订阅注解、
 * AT 资源）做成数据配置，而不是散落在核心逻辑里的硬编码。
 *
 * @param id                 platform id ({@code forge} / {@code neoforge})
 * @param displayName        human readable name carrying the locked version line
 * @param apiPackage         platform API root package ({@code net.minecraftforge} / {@code net.neoforged})
 * @param loaderVersionLine  locked loader version line ({@code 52.x} / {@code 21.1.x})
 * @param descriptorFile     mod descriptor path inside a mod jar
 * @param subscribeAnnotation fully-qualified event-handler annotation name
 * @param atResource         classpath resource of the bundled access transformer
 */
public record FamilyProfileSpec(
        String id,
        String displayName,
        String apiPackage,
        String loaderVersionLine,
        String descriptorFile,
        String subscribeAnnotation,
        String atResource) {

    public FamilyProfileSpec {
        requireText(id, "id");
        requireText(displayName, "displayName");
        requireText(apiPackage, "apiPackage");
        requireText(loaderVersionLine, "loaderVersionLine");
        requireText(descriptorFile, "descriptorFile");
        requireText(subscribeAnnotation, "subscribeAnnotation");
        requireText(atResource, "atResource");
        if (!atResource.startsWith("/")) {
            throw new IllegalArgumentException("atResource must be an absolute classpath resource: " + atResource);
        }
    }

    private static void requireText(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}