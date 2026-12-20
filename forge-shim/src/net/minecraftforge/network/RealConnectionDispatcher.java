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
package net.minecraftforge.network;

import dev.puzzle.platform.forge.family.network.InboundDispatcher;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * 真实连接入站任务主线程调度器（shim 层）。
 *
 * <p>入站帧先在网络线程解码；本实现把已解码 handler 任务排队到当前服务端或客户端主线程执行，
 * 对齐 {@code NetworkEvent.Context.enqueueWork}、NeoForge {@code IPayloadContext.enqueueWork} 与
 * Fabric 主线程语义。连接不可用（非 PLAY 阶段、loopback / 自测）时直接在当前线程执行。</p>
 */
public final class RealConnectionDispatcher implements InboundDispatcher {

    /** Shared instance; stateless apart from the active connection lookups. */
    public static final RealConnectionDispatcher INSTANCE = new RealConnectionDispatcher();

    private RealConnectionDispatcher() {
    }

    @Override
    public void enqueue(Runnable task) {
        Runnable captured = InboundPeer.wrap(task);
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            server.execute(captured);
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && minecraft.getConnection() != null) {
            minecraft.execute(captured);
            return;
        }
        captured.run();
    }

    @Override
    public boolean onMainThread() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            return server.isSameThread();
        }
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft == null || minecraft.isSameThread();
    }
}
