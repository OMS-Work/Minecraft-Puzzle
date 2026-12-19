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
package net.neoforged.neoforge.network.codec;

import com.mojang.datafixers.util.Function7;
import com.mojang.datafixers.util.Function8;
import com.mojang.datafixers.util.Function9;
import com.mojang.datafixers.util.Function10;
import com.mojang.datafixers.util.Function11;
import com.mojang.datafixers.util.Function12;
import com.mojang.datafixers.util.Function13;
import com.mojang.datafixers.util.Function14;
import com.mojang.datafixers.util.Function15;
import com.mojang.datafixers.util.Function16;
import io.netty.buffer.ByteBuf;
import java.util.function.Function;
import net.minecraft.network.codec.StreamCodec;

/** Extra stream codecs NeoForge adds on top of vanilla. */
public final class NeoForgeStreamCodecs {

    private NeoForgeStreamCodecs() {
    }

    /** Encodes an enum constant by ordinal. */
    public static <T extends Enum<T>> StreamCodec<ByteBuf, T> enumCodec(Class<T> enumClass) {
        T[] constants = enumClass.getEnumConstants();
        return StreamCodec.of(
                (buf, value) -> buf.writeByte(value.ordinal()),
                buf -> constants[buf.readByte()]);
    }

    public static <B, C, T1, T2, T3, T4, T5, T6, T7> StreamCodec<B, C> composite(StreamCodec<? super B, T1> codec1,
            Function<C, T1> getter1,
            StreamCodec<? super B, T2> codec2,
            Function<C, T2> getter2,
            StreamCodec<? super B, T3> codec3,
            Function<C, T3> getter3,
            StreamCodec<? super B, T4> codec4,
            Function<C, T4> getter4,
            StreamCodec<? super B, T5> codec5,
            Function<C, T5> getter5,
            StreamCodec<? super B, T6> codec6,
            Function<C, T6> getter6,
            StreamCodec<? super B, T7> codec7,
            Function<C, T7> getter7,
            Function7<T1, T2, T3, T4, T5, T6, T7, C> constructor) {
        return StreamCodec.of(
                (buf, value) -> {
                    codec1.encode(buf, getter1.apply(value));
                    codec2.encode(buf, getter2.apply(value));
                    codec3.encode(buf, getter3.apply(value));
                    codec4.encode(buf, getter4.apply(value));
                    codec5.encode(buf, getter5.apply(value));
                    codec6.encode(buf, getter6.apply(value));
                    codec7.encode(buf, getter7.apply(value));
                },
                buf -> constructor.apply(codec1.decode(buf), codec2.decode(buf), codec3.decode(buf), codec4.decode(buf), codec5.decode(buf), codec6.decode(buf), codec7.decode(buf)));
    }

    public static <B, C, T1, T2, T3, T4, T5, T6, T7, T8> StreamCodec<B, C> composite(StreamCodec<? super B, T1> codec1,
            Function<C, T1> getter1,
            StreamCodec<? super B, T2> codec2,
            Function<C, T2> getter2,
            StreamCodec<? super B, T3> codec3,
            Function<C, T3> getter3,
            StreamCodec<? super B, T4> codec4,
            Function<C, T4> getter4,
            StreamCodec<? super B, T5> codec5,
            Function<C, T5> getter5,
            StreamCodec<? super B, T6> codec6,
            Function<C, T6> getter6,
            StreamCodec<? super B, T7> codec7,
            Function<C, T7> getter7,
            StreamCodec<? super B, T8> codec8,
            Function<C, T8> getter8,
            Function8<T1, T2, T3, T4, T5, T6, T7, T8, C> constructor) {
        return StreamCodec.of(
                (buf, value) -> {
                    codec1.encode(buf, getter1.apply(value));
                    codec2.encode(buf, getter2.apply(value));
                    codec3.encode(buf, getter3.apply(value));
                    codec4.encode(buf, getter4.apply(value));
                    codec5.encode(buf, getter5.apply(value));
                    codec6.encode(buf, getter6.apply(value));
                    codec7.encode(buf, getter7.apply(value));
                    codec8.encode(buf, getter8.apply(value));
                },
                buf -> constructor.apply(codec1.decode(buf), codec2.decode(buf), codec3.decode(buf), codec4.decode(buf), codec5.decode(buf), codec6.decode(buf), codec7.decode(buf), codec8.decode(buf)));
    }

    public static <B, C, T1, T2, T3, T4, T5, T6, T7, T8, T9> StreamCodec<B, C> composite(StreamCodec<? super B, T1> codec1,
            Function<C, T1> getter1,
            StreamCodec<? super B, T2> codec2,
            Function<C, T2> getter2,
            StreamCodec<? super B, T3> codec3,
            Function<C, T3> getter3,
            StreamCodec<? super B, T4> codec4,
            Function<C, T4> getter4,
            StreamCodec<? super B, T5> codec5,
            Function<C, T5> getter5,
            StreamCodec<? super B, T6> codec6,
            Function<C, T6> getter6,
            StreamCodec<? super B, T7> codec7,
            Function<C, T7> getter7,
            StreamCodec<? super B, T8> codec8,
            Function<C, T8> getter8,
            StreamCodec<? super B, T9> codec9,
            Function<C, T9> getter9,
            Function9<T1, T2, T3, T4, T5, T6, T7, T8, T9, C> constructor) {
        return StreamCodec.of(
                (buf, value) -> {
                    codec1.encode(buf, getter1.apply(value));
                    codec2.encode(buf, getter2.apply(value));
                    codec3.encode(buf, getter3.apply(value));
                    codec4.encode(buf, getter4.apply(value));
                    codec5.encode(buf, getter5.apply(value));
                    codec6.encode(buf, getter6.apply(value));
                    codec7.encode(buf, getter7.apply(value));
                    codec8.encode(buf, getter8.apply(value));
                    codec9.encode(buf, getter9.apply(value));
                },
                buf -> constructor.apply(codec1.decode(buf), codec2.decode(buf), codec3.decode(buf), codec4.decode(buf), codec5.decode(buf), codec6.decode(buf), codec7.decode(buf), codec8.decode(buf), codec9.decode(buf)));
    }

    public static <B, C, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10> StreamCodec<B, C> composite(StreamCodec<? super B, T1> codec1,
            Function<C, T1> getter1,
            StreamCodec<? super B, T2> codec2,
            Function<C, T2> getter2,
            StreamCodec<? super B, T3> codec3,
            Function<C, T3> getter3,
            StreamCodec<? super B, T4> codec4,
            Function<C, T4> getter4,
            StreamCodec<? super B, T5> codec5,
            Function<C, T5> getter5,
            StreamCodec<? super B, T6> codec6,
            Function<C, T6> getter6,
            StreamCodec<? super B, T7> codec7,
            Function<C, T7> getter7,
            StreamCodec<? super B, T8> codec8,
            Function<C, T8> getter8,
            StreamCodec<? super B, T9> codec9,
            Function<C, T9> getter9,
            StreamCodec<? super B, T10> codec10,
            Function<C, T10> getter10,
            Function10<T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, C> constructor) {
        return StreamCodec.of(
                (buf, value) -> {
                    codec1.encode(buf, getter1.apply(value));
                    codec2.encode(buf, getter2.apply(value));
                    codec3.encode(buf, getter3.apply(value));
                    codec4.encode(buf, getter4.apply(value));
                    codec5.encode(buf, getter5.apply(value));
                    codec6.encode(buf, getter6.apply(value));
                    codec7.encode(buf, getter7.apply(value));
                    codec8.encode(buf, getter8.apply(value));
                    codec9.encode(buf, getter9.apply(value));
                    codec10.encode(buf, getter10.apply(value));
                },
                buf -> constructor.apply(codec1.decode(buf), codec2.decode(buf), codec3.decode(buf), codec4.decode(buf), codec5.decode(buf), codec6.decode(buf), codec7.decode(buf), codec8.decode(buf), codec9.decode(buf), codec10.decode(buf)));
    }

    public static <B, C, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11> StreamCodec<B, C> composite(StreamCodec<? super B, T1> codec1,
            Function<C, T1> getter1,
            StreamCodec<? super B, T2> codec2,
            Function<C, T2> getter2,
            StreamCodec<? super B, T3> codec3,
            Function<C, T3> getter3,
            StreamCodec<? super B, T4> codec4,
            Function<C, T4> getter4,
            StreamCodec<? super B, T5> codec5,
            Function<C, T5> getter5,
            StreamCodec<? super B, T6> codec6,
            Function<C, T6> getter6,
            StreamCodec<? super B, T7> codec7,
            Function<C, T7> getter7,
            StreamCodec<? super B, T8> codec8,
            Function<C, T8> getter8,
            StreamCodec<? super B, T9> codec9,
            Function<C, T9> getter9,
            StreamCodec<? super B, T10> codec10,
            Function<C, T10> getter10,
            StreamCodec<? super B, T11> codec11,
            Function<C, T11> getter11,
            Function11<T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, C> constructor) {
        return StreamCodec.of(
                (buf, value) -> {
                    codec1.encode(buf, getter1.apply(value));
                    codec2.encode(buf, getter2.apply(value));
                    codec3.encode(buf, getter3.apply(value));
                    codec4.encode(buf, getter4.apply(value));
                    codec5.encode(buf, getter5.apply(value));
                    codec6.encode(buf, getter6.apply(value));
                    codec7.encode(buf, getter7.apply(value));
                    codec8.encode(buf, getter8.apply(value));
                    codec9.encode(buf, getter9.apply(value));
                    codec10.encode(buf, getter10.apply(value));
                    codec11.encode(buf, getter11.apply(value));
                },
                buf -> constructor.apply(codec1.decode(buf), codec2.decode(buf), codec3.decode(buf), codec4.decode(buf), codec5.decode(buf), codec6.decode(buf), codec7.decode(buf), codec8.decode(buf), codec9.decode(buf), codec10.decode(buf), codec11.decode(buf)));
    }

    public static <B, C, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12> StreamCodec<B, C> composite(StreamCodec<? super B, T1> codec1,
            Function<C, T1> getter1,
            StreamCodec<? super B, T2> codec2,
            Function<C, T2> getter2,
            StreamCodec<? super B, T3> codec3,
            Function<C, T3> getter3,
            StreamCodec<? super B, T4> codec4,
            Function<C, T4> getter4,
            StreamCodec<? super B, T5> codec5,
            Function<C, T5> getter5,
            StreamCodec<? super B, T6> codec6,
            Function<C, T6> getter6,
            StreamCodec<? super B, T7> codec7,
            Function<C, T7> getter7,
            StreamCodec<? super B, T8> codec8,
            Function<C, T8> getter8,
            StreamCodec<? super B, T9> codec9,
            Function<C, T9> getter9,
            StreamCodec<? super B, T10> codec10,
            Function<C, T10> getter10,
            StreamCodec<? super B, T11> codec11,
            Function<C, T11> getter11,
            StreamCodec<? super B, T12> codec12,
            Function<C, T12> getter12,
            Function12<T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, C> constructor) {
        return StreamCodec.of(
                (buf, value) -> {
                    codec1.encode(buf, getter1.apply(value));
                    codec2.encode(buf, getter2.apply(value));
                    codec3.encode(buf, getter3.apply(value));
                    codec4.encode(buf, getter4.apply(value));
                    codec5.encode(buf, getter5.apply(value));
                    codec6.encode(buf, getter6.apply(value));
                    codec7.encode(buf, getter7.apply(value));
                    codec8.encode(buf, getter8.apply(value));
                    codec9.encode(buf, getter9.apply(value));
                    codec10.encode(buf, getter10.apply(value));
                    codec11.encode(buf, getter11.apply(value));
                    codec12.encode(buf, getter12.apply(value));
                },
                buf -> constructor.apply(codec1.decode(buf), codec2.decode(buf), codec3.decode(buf), codec4.decode(buf), codec5.decode(buf), codec6.decode(buf), codec7.decode(buf), codec8.decode(buf), codec9.decode(buf), codec10.decode(buf), codec11.decode(buf), codec12.decode(buf)));
    }

    public static <B, C, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13> StreamCodec<B, C> composite(StreamCodec<? super B, T1> codec1,
            Function<C, T1> getter1,
            StreamCodec<? super B, T2> codec2,
            Function<C, T2> getter2,
            StreamCodec<? super B, T3> codec3,
            Function<C, T3> getter3,
            StreamCodec<? super B, T4> codec4,
            Function<C, T4> getter4,
            StreamCodec<? super B, T5> codec5,
            Function<C, T5> getter5,
            StreamCodec<? super B, T6> codec6,
            Function<C, T6> getter6,
            StreamCodec<? super B, T7> codec7,
            Function<C, T7> getter7,
            StreamCodec<? super B, T8> codec8,
            Function<C, T8> getter8,
            StreamCodec<? super B, T9> codec9,
            Function<C, T9> getter9,
            StreamCodec<? super B, T10> codec10,
            Function<C, T10> getter10,
            StreamCodec<? super B, T11> codec11,
            Function<C, T11> getter11,
            StreamCodec<? super B, T12> codec12,
            Function<C, T12> getter12,
            StreamCodec<? super B, T13> codec13,
            Function<C, T13> getter13,
            Function13<T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, C> constructor) {
        return StreamCodec.of(
                (buf, value) -> {
                    codec1.encode(buf, getter1.apply(value));
                    codec2.encode(buf, getter2.apply(value));
                    codec3.encode(buf, getter3.apply(value));
                    codec4.encode(buf, getter4.apply(value));
                    codec5.encode(buf, getter5.apply(value));
                    codec6.encode(buf, getter6.apply(value));
                    codec7.encode(buf, getter7.apply(value));
                    codec8.encode(buf, getter8.apply(value));
                    codec9.encode(buf, getter9.apply(value));
                    codec10.encode(buf, getter10.apply(value));
                    codec11.encode(buf, getter11.apply(value));
                    codec12.encode(buf, getter12.apply(value));
                    codec13.encode(buf, getter13.apply(value));
                },
                buf -> constructor.apply(codec1.decode(buf), codec2.decode(buf), codec3.decode(buf), codec4.decode(buf), codec5.decode(buf), codec6.decode(buf), codec7.decode(buf), codec8.decode(buf), codec9.decode(buf), codec10.decode(buf), codec11.decode(buf), codec12.decode(buf), codec13.decode(buf)));
    }

    public static <B, C, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14> StreamCodec<B, C> composite(StreamCodec<? super B, T1> codec1,
            Function<C, T1> getter1,
            StreamCodec<? super B, T2> codec2,
            Function<C, T2> getter2,
            StreamCodec<? super B, T3> codec3,
            Function<C, T3> getter3,
            StreamCodec<? super B, T4> codec4,
            Function<C, T4> getter4,
            StreamCodec<? super B, T5> codec5,
            Function<C, T5> getter5,
            StreamCodec<? super B, T6> codec6,
            Function<C, T6> getter6,
            StreamCodec<? super B, T7> codec7,
            Function<C, T7> getter7,
            StreamCodec<? super B, T8> codec8,
            Function<C, T8> getter8,
            StreamCodec<? super B, T9> codec9,
            Function<C, T9> getter9,
            StreamCodec<? super B, T10> codec10,
            Function<C, T10> getter10,
            StreamCodec<? super B, T11> codec11,
            Function<C, T11> getter11,
            StreamCodec<? super B, T12> codec12,
            Function<C, T12> getter12,
            StreamCodec<? super B, T13> codec13,
            Function<C, T13> getter13,
            StreamCodec<? super B, T14> codec14,
            Function<C, T14> getter14,
            Function14<T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, C> constructor) {
        return StreamCodec.of(
                (buf, value) -> {
                    codec1.encode(buf, getter1.apply(value));
                    codec2.encode(buf, getter2.apply(value));
                    codec3.encode(buf, getter3.apply(value));
                    codec4.encode(buf, getter4.apply(value));
                    codec5.encode(buf, getter5.apply(value));
                    codec6.encode(buf, getter6.apply(value));
                    codec7.encode(buf, getter7.apply(value));
                    codec8.encode(buf, getter8.apply(value));
                    codec9.encode(buf, getter9.apply(value));
                    codec10.encode(buf, getter10.apply(value));
                    codec11.encode(buf, getter11.apply(value));
                    codec12.encode(buf, getter12.apply(value));
                    codec13.encode(buf, getter13.apply(value));
                    codec14.encode(buf, getter14.apply(value));
                },
                buf -> constructor.apply(codec1.decode(buf), codec2.decode(buf), codec3.decode(buf), codec4.decode(buf), codec5.decode(buf), codec6.decode(buf), codec7.decode(buf), codec8.decode(buf), codec9.decode(buf), codec10.decode(buf), codec11.decode(buf), codec12.decode(buf), codec13.decode(buf), codec14.decode(buf)));
    }

    public static <B, C, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, T15> StreamCodec<B, C> composite(StreamCodec<? super B, T1> codec1,
            Function<C, T1> getter1,
            StreamCodec<? super B, T2> codec2,
            Function<C, T2> getter2,
            StreamCodec<? super B, T3> codec3,
            Function<C, T3> getter3,
            StreamCodec<? super B, T4> codec4,
            Function<C, T4> getter4,
            StreamCodec<? super B, T5> codec5,
            Function<C, T5> getter5,
            StreamCodec<? super B, T6> codec6,
            Function<C, T6> getter6,
            StreamCodec<? super B, T7> codec7,
            Function<C, T7> getter7,
            StreamCodec<? super B, T8> codec8,
            Function<C, T8> getter8,
            StreamCodec<? super B, T9> codec9,
            Function<C, T9> getter9,
            StreamCodec<? super B, T10> codec10,
            Function<C, T10> getter10,
            StreamCodec<? super B, T11> codec11,
            Function<C, T11> getter11,
            StreamCodec<? super B, T12> codec12,
            Function<C, T12> getter12,
            StreamCodec<? super B, T13> codec13,
            Function<C, T13> getter13,
            StreamCodec<? super B, T14> codec14,
            Function<C, T14> getter14,
            StreamCodec<? super B, T15> codec15,
            Function<C, T15> getter15,
            Function15<T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, T15, C> constructor) {
        return StreamCodec.of(
                (buf, value) -> {
                    codec1.encode(buf, getter1.apply(value));
                    codec2.encode(buf, getter2.apply(value));
                    codec3.encode(buf, getter3.apply(value));
                    codec4.encode(buf, getter4.apply(value));
                    codec5.encode(buf, getter5.apply(value));
                    codec6.encode(buf, getter6.apply(value));
                    codec7.encode(buf, getter7.apply(value));
                    codec8.encode(buf, getter8.apply(value));
                    codec9.encode(buf, getter9.apply(value));
                    codec10.encode(buf, getter10.apply(value));
                    codec11.encode(buf, getter11.apply(value));
                    codec12.encode(buf, getter12.apply(value));
                    codec13.encode(buf, getter13.apply(value));
                    codec14.encode(buf, getter14.apply(value));
                    codec15.encode(buf, getter15.apply(value));
                },
                buf -> constructor.apply(codec1.decode(buf), codec2.decode(buf), codec3.decode(buf), codec4.decode(buf), codec5.decode(buf), codec6.decode(buf), codec7.decode(buf), codec8.decode(buf), codec9.decode(buf), codec10.decode(buf), codec11.decode(buf), codec12.decode(buf), codec13.decode(buf), codec14.decode(buf), codec15.decode(buf)));
    }

    public static <B, C, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, T15, T16> StreamCodec<B, C> composite(StreamCodec<? super B, T1> codec1,
            Function<C, T1> getter1,
            StreamCodec<? super B, T2> codec2,
            Function<C, T2> getter2,
            StreamCodec<? super B, T3> codec3,
            Function<C, T3> getter3,
            StreamCodec<? super B, T4> codec4,
            Function<C, T4> getter4,
            StreamCodec<? super B, T5> codec5,
            Function<C, T5> getter5,
            StreamCodec<? super B, T6> codec6,
            Function<C, T6> getter6,
            StreamCodec<? super B, T7> codec7,
            Function<C, T7> getter7,
            StreamCodec<? super B, T8> codec8,
            Function<C, T8> getter8,
            StreamCodec<? super B, T9> codec9,
            Function<C, T9> getter9,
            StreamCodec<? super B, T10> codec10,
            Function<C, T10> getter10,
            StreamCodec<? super B, T11> codec11,
            Function<C, T11> getter11,
            StreamCodec<? super B, T12> codec12,
            Function<C, T12> getter12,
            StreamCodec<? super B, T13> codec13,
            Function<C, T13> getter13,
            StreamCodec<? super B, T14> codec14,
            Function<C, T14> getter14,
            StreamCodec<? super B, T15> codec15,
            Function<C, T15> getter15,
            StreamCodec<? super B, T16> codec16,
            Function<C, T16> getter16,
            Function16<T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, T15, T16, C> constructor) {
        return StreamCodec.of(
                (buf, value) -> {
                    codec1.encode(buf, getter1.apply(value));
                    codec2.encode(buf, getter2.apply(value));
                    codec3.encode(buf, getter3.apply(value));
                    codec4.encode(buf, getter4.apply(value));
                    codec5.encode(buf, getter5.apply(value));
                    codec6.encode(buf, getter6.apply(value));
                    codec7.encode(buf, getter7.apply(value));
                    codec8.encode(buf, getter8.apply(value));
                    codec9.encode(buf, getter9.apply(value));
                    codec10.encode(buf, getter10.apply(value));
                    codec11.encode(buf, getter11.apply(value));
                    codec12.encode(buf, getter12.apply(value));
                    codec13.encode(buf, getter13.apply(value));
                    codec14.encode(buf, getter14.apply(value));
                    codec15.encode(buf, getter15.apply(value));
                    codec16.encode(buf, getter16.apply(value));
                },
                buf -> constructor.apply(codec1.decode(buf), codec2.decode(buf), codec3.decode(buf), codec4.decode(buf), codec5.decode(buf), codec6.decode(buf), codec7.decode(buf), codec8.decode(buf), codec9.decode(buf), codec10.decode(buf), codec11.decode(buf), codec12.decode(buf), codec13.decode(buf), codec14.decode(buf), codec15.decode(buf), codec16.decode(buf)));
    }
}
