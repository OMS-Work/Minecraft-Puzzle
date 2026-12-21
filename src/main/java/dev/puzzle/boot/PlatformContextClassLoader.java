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
package dev.puzzle.boot;

import dev.puzzle.adapter.Platform;

/** 为每个平台准备一个"身份正确"的线程上下文类加载器（TCCL）。 模组常用 TCCL 的包名反推自己在哪个加载器里（Fabric 看 {@code net.fabricmc.loader.impl.launch.knot}，NeoForge 看 {@code cpw.mods.modlauncher}）。 真实加载器里 TCCL 类型天然匹配，而 Puzzle 的 {@link… */
final class PlatformContextClassLoader {

    private static volatile ClassLoader fabric;
    private static volatile ClassLoader neoforge;

    private PlatformContextClassLoader() {
    }

    static ClassLoader defaultFor(ClassLoader delegate) {
        String platform = System.getProperty("puzzle.platform", "");
        if (platform.contains("fabric")) {
            return of(Platform.FABRIC, delegate);
        }
        if (platform.contains("neoforge")) {
            return of(Platform.NEOFORGE, delegate);
        }
        return delegate;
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
