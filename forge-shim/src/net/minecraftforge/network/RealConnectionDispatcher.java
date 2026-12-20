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
