/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.loader.impl.launch.knot;

/**
 * 只借用 Fabric Knot 的"类加载器身份"。
 *
 * <p>不少模组通过线程上下文类加载器（TCCL）的包名判断自己在哪个加载器里运行，
 * 例如 HuskyUI/Effortless 的 {@code PlatformLoader} 会检查 TCCL 的类是否位于
 * {@code net.fabricmc.loader.impl.launch.knot}，否则直接抛
 * {@code IllegalStateException: Unknown loader}。调用 Fabric 模组入口点时把 TCCL
 * 临时换成这个包装类即可让判断成立；真正的类与资源加载全部委托给父加载器。</p>
 */
public final class PuzzleKnotClassLoader extends ClassLoader {

    public PuzzleKnotClassLoader(ClassLoader delegate) {
        super(delegate);
    }
}