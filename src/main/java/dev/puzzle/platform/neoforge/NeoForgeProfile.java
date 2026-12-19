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
package dev.puzzle.platform.neoforge;

import dev.puzzle.platform.forge.family.FamilyProfile;
import dev.puzzle.platform.forge.family.FamilyProfileSpec;
import dev.puzzle.platform.forge.family.FamilyRuntime;

/**
 * {@code platform-neoforge} 配置档（重构方案 §3.1 / §5 P4 阶段 H）：NeoForge 21.1.x 线的版本差异配置。
 * 与 {@code platform-forge} 共享 {@link dev.puzzle.platform.forge.family.ForgePlatformFamily}，
 * 仅 API 包（{@code net.neoforged}）、描述符（{@code META-INF/neoforge.mods.toml}）与订阅注解不同。
 * 默认不注册进 {@code PlatformAdapters}。
 */
public final class NeoForgeProfile extends FamilyProfile {

    public static final String ID = "neoforge";
    public static final String API_PACKAGE = "net.neoforged";
    public static final String LOADER_VERSION_LINE = "21.1.x";
    public static final String DESCRIPTOR_FILE = "META-INF/neoforge.mods.toml";
    public static final String SUBSCRIBE_ANNOTATION = "net.neoforged.bus.api.SubscribeEvent";

    private static final NeoForgeProfile INSTANCE = new NeoForgeProfile();

    private NeoForgeProfile() {
        super(new FamilyProfileSpec(
                ID,
                "NeoForge " + dev.puzzle.platform.forge.family.ForgePlatformFamily.MC_VERSION
                        + " (" + LOADER_VERSION_LINE + ")",
                API_PACKAGE,
                LOADER_VERSION_LINE,
                DESCRIPTOR_FILE,
                SUBSCRIBE_ANNOTATION,
                FamilyRuntime.BUNDLED_AT_RESOURCE));
    }

    /** Stateless profile instance. */
    public static NeoForgeProfile instance() {
        return INSTANCE;
    }
}