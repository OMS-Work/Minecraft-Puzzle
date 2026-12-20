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

import dev.puzzle.kernel.spi.PlatformAdapter;
import dev.puzzle.kernel.spi.RegistryMode;

/**
 * Forge 系共享内核（重构方案 §3.1 {@code platform-forge-family}）的版本线描述符。
 *
 * <p>锁定基线（方案 §8.1）：Minecraft 1.21.1、JDK 21、Forge 1.21.1-52.x 线；注册表时序为
 * {@link RegistryMode#STAGED}（DeferredRegister 暂存、事件批量落地、冻结后不可写）。</p>
 *
 * <p><b>并存设计（P4 起步波次）</b>：本描述符实现 {@link PlatformAdapter} 仅为 SPI 契约对齐，
 * 不会被 {@code PlatformAdapters} 注册，也不进入默认启动链路；现有
 * {@code dev.puzzle.adapter.forge.ForgeAdapter} 与 {@code dev.puzzle.compat.*} 的运行时行为
 * 保持零变化。后续波次再由 opt-in 装配路径把家族内核接上。</p>
 */
public final class ForgePlatformFamily implements PlatformAdapter {

    /** Stable family id shared by the Forge / NeoForge profiles. */
    public static final String FAMILY_ID = "forge-family";
    /** Platform id this profile describes (matches {@code Platform.FORGE.id()}). */
    public static final String PLATFORM_ID = "forge";
    /** Locked Minecraft version line. */
    public static final String MC_VERSION = "1.21.1";
    /** Locked Forge version line. */
    public static final String FORGE_VERSION_LINE = "52.x";
    /** Locked Java release. */
    public static final String JDK_VERSION = "21";

    private static final ForgePlatformFamily INSTANCE = new ForgePlatformFamily();

    private ForgePlatformFamily() {
    }

    /** Shared descriptor instance; stateless and thread-safe. */
    public static ForgePlatformFamily instance() {
        return INSTANCE;
    }

    @Override
    public String id() {
        return PLATFORM_ID;
    }

    @Override
    public String displayName() {
        return "Forge " + MC_VERSION + " (" + FORGE_VERSION_LINE + ")";
    }

    @Override
    public RegistryMode registryMode() {
        // Forge collects DeferredRegister/RegistryObject registrations and flushes them on registry events.
        return RegistryMode.STAGED;
    }

    /** Family id shared across the Forge / NeoForge profiles. */
    public String familyId() {
        return FAMILY_ID;
    }

    /** Locked Minecraft version line ({@code 1.21.1}). */
    public String mcVersion() {
        return MC_VERSION;
    }

    /** Locked Forge version line ({@code 52.x}). */
    public String forgeVersionLine() {
        return FORGE_VERSION_LINE;
    }

    /** Locked Java release ({@code 21}). */
    public String jdkVersion() {
        return JDK_VERSION;
    }

    /** Does this family descriptor cover the given platform id? */
    public boolean matches(String platformId) {
        return PLATFORM_ID.equals(platformId);
    }
}
