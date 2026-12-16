/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.boot;

import dev.puzzle.adapter.Platform;

/**
 * 为每个平台准备一个"身份正确"的线程上下文类加载器（TCCL）。
 *
 * <p>模组常用 TCCL 的包名反推自己在哪个加载器里（Fabric 看
 * {@code net.fabricmc.loader.impl.launch.knot}，NeoForge 看 {@code cpw.mods.modlauncher}）。
 * 真实加载器里 TCCL 类型天然匹配，而 Puzzle 的 {@link GameClassLoader} 落在
 * {@code dev.puzzle.boot} 包下，会让这类判断直接失败。这里给每个平台一个只做身份包装、
 * 实际全部委托的加载器，模组入口点执行期间把 TCCL 临时换过去。</p>
 */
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