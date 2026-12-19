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

import dev.puzzle.platform.forge.family.network.LogicalSide;
import dev.puzzle.platform.forge.family.network.MessageContext;

/**
 * Forge 网络事件最小形状（1.21.1 {@code NetworkEvent}）。
 *
 * <p>入站回调上下文记录方向、本端点侧别与派发来源；真实玩家/连接对象在后续波次接入平台连接后
 * 由 shim 层填写。</p>
 */
public abstract class NetworkEvent {

    /** Per-message context handed to the registered handler. */
    public static final class Context {

        private final MessageContext familyContext;
        private Object sender;
        private Object recipient;
        private boolean packetHandled;

        public Context(MessageContext familyContext) {
            this.familyContext = familyContext;
            this.packetHandled = familyContext.handled();
        }

        /** The player/connection that sent the message; null in loopback mode. */
        public Object getSender() {
            return sender;
        }

        /** Set the sender/connection that sent the message (shim layer). */
        public void setSender(Object sender) {
            this.sender = sender;
        }

        /** Recipient selected by the distributor; null until recipient routing lands. */
        public Object getRecipient() {
            return recipient;
        }

        /** Set the selected recipient (shim layer). */
        public void setRecipient(Object recipient) {
            this.recipient = recipient;
        }

        /** Direction the message arrived on. */
        public NetworkDirection getDirection() {
            return NetworkDirection.valueOf(familyContext.direction().name());
        }

        /** Logical side this endpoint runs on; {@code null} on the legacy loopback channel. */
        public LogicalSide getSide() {
            return familyContext.side();
        }

        /** Dispatch origin tag; {@code "loopback"} for in-JVM loopback, {@code "socket"} for TCP. */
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
