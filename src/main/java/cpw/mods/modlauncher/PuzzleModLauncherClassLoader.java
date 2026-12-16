/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package cpw.mods.modlauncher;

/**
 * 只借用 ModLauncher 的"类加载器身份"。
 *
 * <p>真实 NeoForge 下 TCCL 是 {@code cpw.mods.modlauncher.TransformingClassLoader}；
 * 部分模组（例如 Effortless 的 {@code PlatformLoader}）用它区分 Forge / NeoForge，
 * 并进一步用 {@code getDefinedPackage("net.neoforged.neoforge.server")} 是否存在来判定
 * NeoForge。这里预先定义该包，让判断落到 NeoForge 分支。</p>
 */
public final class PuzzleModLauncherClassLoader extends ClassLoader {

    public PuzzleModLauncherClassLoader(ClassLoader delegate) {
        super(delegate);
        try {
            definePackage("net.neoforged.neoforge.server", null, null, null, null, null, null, null);
        } catch (IllegalArgumentException ignored) {
            // 包已经定义过（重复创建加载器时）
        }
    }
}