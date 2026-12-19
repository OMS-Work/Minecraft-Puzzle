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