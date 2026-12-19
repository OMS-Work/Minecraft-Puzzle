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