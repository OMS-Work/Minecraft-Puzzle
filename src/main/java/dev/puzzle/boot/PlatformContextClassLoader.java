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
package dev.puzzle.boot;

import dev.puzzle.adapter.Platform;

/** 为每个平台准备一个"身份正确"的线程上下文类加载器（TCCL）。 模组常用 TCCL 的包名反推自己在哪个加载器里（Fabric 看 {@code net.fabricmc.loader.impl.launch.knot}，NeoForge 看 {@code cpw.mods.modlauncher}）。 真实加载器里 TCCL 类型天然匹配，而 Puzzle 的 {@link… */
final class PlatformContextClassLoader {

    private static volatile ClassLoader fabric;
    private static volatile ClassLoader neoforge;

    private PlatformContextClassLoader() {
    }

    static ClassLoader of(Platform platform, ClassLoader delegate) {
        if (platform == Platform.NEOFORGE) {
            ClassLoader loader = neoforge;
            if (loader == null) {
                loader = new cpw.mods.modlauncher.PuzzleModLauncherClassLoader(delegate);
                neoforge = loader;
            }
            return loader;
        }
        if (platform == Platform.FABRIC) {
            ClassLoader loader = fabric;
            if (loader == null) {
                loader = new net.fabricmc.loader.impl.launch.knot.PuzzleKnotClassLoader(delegate);
                fabric = loader;
            }
            return loader;
        }
        // 原生 Puzzle / Forge 模组没有这类探测，保持原样
        return delegate;
    }
}
