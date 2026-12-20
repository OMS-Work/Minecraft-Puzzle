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
package dev.puzzle.platform.forge;

import dev.puzzle.platform.forge.family.FamilyProfile;
import dev.puzzle.platform.forge.family.FamilyProfileSpec;
import dev.puzzle.platform.forge.family.FamilyRuntime;

/**
 * {@code platform-forge} 配置档（重构方案 §3.1 / §5 P4）：Forge 1.21.1-52.x 线的版本差异配置。
 *
 * <p>只描述差异（API 包 {@code net.minecraftforge}、描述符 {@code META-INF/mods.toml}、
 * 订阅注解 {@code net.minecraftforge.eventbus.api.SubscribeEvent}、AT 资源），共享语义来自
 * {@link dev.puzzle.platform.forge.family.ForgePlatformFamily}。默认不注册进
 * {@code PlatformAdapters}，见 {@code dev.puzzle.platform.PlatformProfiles} 的 opt-in 开关。</p>
 */
public final class ForgeProfile extends FamilyProfile {

    public static final String ID = "forge";
    public static final String API_PACKAGE = "net.minecraftforge";
    public static final String LOADER_VERSION_LINE = "52.x";
    public static final String DESCRIPTOR_FILE = "META-INF/mods.toml";
    public static final String SUBSCRIBE_ANNOTATION = "net.minecraftforge.eventbus.api.SubscribeEvent";

    private static final ForgeProfile INSTANCE = new ForgeProfile();

    private ForgeProfile() {
        super(new FamilyProfileSpec(
                ID,
                "Forge " + dev.puzzle.platform.forge.family.ForgePlatformFamily.MC_VERSION
                        + " (" + LOADER_VERSION_LINE + ")",
                API_PACKAGE,
                LOADER_VERSION_LINE,
                DESCRIPTOR_FILE,
                SUBSCRIBE_ANNOTATION,
                FamilyRuntime.BUNDLED_AT_RESOURCE));
    }

    /** Stateless profile instance. */
    public static ForgeProfile instance() {
        return INSTANCE;
    }
}