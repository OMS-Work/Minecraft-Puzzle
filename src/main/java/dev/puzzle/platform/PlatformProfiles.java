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
package dev.puzzle.platform;

import dev.puzzle.kernel.spi.PlatformAdapter;
import dev.puzzle.kernel.spi.PlatformAdapters;
import dev.puzzle.platform.forge.ForgeProfile;
import dev.puzzle.platform.neoforge.NeoForgeProfile;

import java.util.List;

/**
 * Forge 系配置档的 opt-in 装配入口（P4 阶段 H）。
 *
 * <p>默认关闭：不调用 {@link #register()} 时 {@code PlatformAdapters} 里仍是既有适配器视图，
 * 启动链路行为零变化。显式开启方式：系统属性 {@code -Dpuzzle.platform.family.profiles=true}
 * （{@code Bootstrap} 在发现模组后调用 {@link #registerIfEnabled()}）。</p>
 */
public final class PlatformProfiles {

    /** System property: opt-in registration of the forge-family profiles into PlatformAdapters. */
    public static final String REGISTER_PROPERTY = "puzzle.platform.family.profiles";

    private PlatformProfiles() {
    }

    /** Whether the opt-in profile registration is enabled for this JVM. */
    public static boolean registrationEnabled() {
        return Boolean.getBoolean(REGISTER_PROPERTY);
    }

    /**
     * Register the Forge &amp; NeoForge profile descriptors when the opt-in property is set.
     *
     * @return {@code true} when registration happened
     */
    public static boolean registerIfEnabled() {
        if (!registrationEnabled()) {
            return false;
        }
        register();
        return true;
    }

    /** Register both profile descriptors into {@link PlatformAdapters} (replaces same-id entries). */
    public static void register() {
        for (PlatformAdapter profile : profiles()) {
            PlatformAdapters.register(profile);
        }
    }

    /** The two Forge-family profile descriptors (Forge first, then NeoForge). */
    public static List<PlatformAdapter> profiles() {
        return List.of(ForgeProfile.instance(), NeoForgeProfile.instance());
    }
}