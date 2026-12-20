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

import java.util.Objects;

/**
 * Forge {@code Channel} 抽象基类（1.21.1 形状）。
 *
 * <p>本 shim 只承载通道公共形状与内嵌的 {@link VersionTest} 版本协商谓词；真正的消息编解码、
 * 派发与传输由 {@link SimpleChannel} 及其家族内核 {@code ChannelService} 承担。外层泛型与
 * 连接校验方法对齐上游 {@code net.minecraftforge.network.Channel}，供模组的方法引用与类型
 * 解析在编译/加载期解析到同一形状。</p>
 */
public abstract class Channel<MSG> {

    protected Channel() {
    }

    /**
     * Version compatibility predicate used during the login handshake.
     *
     * <p>Status 描述远端是否知晓本频道；只有 {@link Status#PRESENT} 时版本号参数才有效。</p>
     */
    @FunctionalInterface
    public interface VersionTest {

        /** Accept a vanilla (unmodified) remote connection. */
        VersionTest ACCEPT_VANILLA = (status, version) -> status == Status.VANILLA;

        /** Accept a modded remote that does not list this channel. */
        VersionTest ACCEPT_MISSING = (status, version) -> status == Status.MISSING;

        /** Accept only an exact protocol-version match against a present channel. */
        static VersionTest exact(int version) {
            return (status, remoteVersion) -> status == Status.PRESENT && version == remoteVersion;
        }

        /**
         * Test whether the remote side may connect.
         *
         * @param status       what the remote knows about this channel
         * @param remoteVersion protocol version presented by the remote (only valid when
         *                      {@code status == Status.PRESENT})
         * @return {@code true} to allow the connection
         */
        boolean accepts(Status status, int remoteVersion);

        /** Logical negation of this test. */
        default VersionTest negate() {
            return (status, version) -> !accepts(status, version);
        }

        /** Short-circuiting logical AND with another test. */
        default VersionTest and(VersionTest other) {
            Objects.requireNonNull(other);
            return (status, version) -> accepts(status, version) && other.accepts(status, version);
        }

        /** Short-circuiting logical OR with another test. */
        default VersionTest or(VersionTest other) {
            Objects.requireNonNull(other);
            return (status, version) -> accepts(status, version) || other.accepts(status, version);
        }

        /** Whether the remote knows about this channel. */
        enum Status {
            /** Remote is unmodified vanilla; no channel list was exchanged. */
            VANILLA,
            /** Remote is modded but its channel list does not include this channel. */
            MISSING,
            /** Remote sent the channel list and this channel is present. */
            PRESENT
        }
    }
}
