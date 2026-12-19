/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.minecraftforge.network;

import dev.puzzle.platform.forge.family.network.MessageContext;

/**
 * Forge 网络事件最小形状（1.21.1 {@code NetworkEvent}）。
 *
 * <p>当前 loopback 派发下，{@link Context} 只记录方向与来源标识；真实玩家/连接对象在后续波次
 * 接入平台连接后由 shim 层填写。</p>
 */
public abstract class NetworkEvent {

    /** Per-message context handed to the registered handler. */
    public static final class Context {

        private final MessageContext familyContext;
        private Object sender;
        private boolean packetHandled;

        public Context(MessageContext familyContext) {
            this.familyContext = familyContext;
        }

        /** The player/connection that sent the message; null in loopback mode. */
        public Object getSender() {
            return sender;
        }

        /** Direction the message arrived on. */
        public NetworkDirection getDirection() {
            return NetworkDirection.valueOf(familyContext.direction().name());
        }

        /** Dispatch origin tag; {@code "loopback"} for in-JVM loopback delivery. */
        public String getOrigin() {
            return familyContext.origin();
        }

        /** Mark the packet as handled (Forge {@code setPacketHandled} semantics). */
        public void setPacketHandled(boolean handled) {
            this.packetHandled = handled;
        }

        /** Whether the packet was marked handled. */
        public boolean isPacketHandled() {
            return packetHandled;
        }
    }
}
