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
package net.createmod.catnip.lang;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Minimal translatable-component builder compatible with Catnip's LangBuilder. */
public class LangBuilder {

    private final String namespace;
    private String key;
    private Object[] args = new Object[0];
    private ChatFormatting color;

    public LangBuilder(String namespace) {
        this.namespace = namespace;
    }

    public LangBuilder translate(String key, Object... args) {
        this.key = key == null || key.isEmpty() ? namespace : namespace + "." + key;
        this.args = args == null ? new Object[0] : args;
        return this;
    }

    public LangBuilder style(ChatFormatting color) {
        this.color = color;
        return this;
    }

    public void forGoggles(List<?> tooltip, int indent) {
    }

    public MutableComponent component() {
        String id = key == null ? namespace : key;
        MutableComponent component = args.length == 0
                ? Component.translatable(id)
                : Component.translatable(id, args);
        return color == null ? component : component.withStyle(color);
    }
}