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
package net.neoforged.neoforge.client.autopuzzle;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Tiny local natural-language front end for AUTO Puzzle. No network, no model files: a deterministic intent classifier plus slot filler. */
final class LocalNlu {

    private static final Map<String, String> BLOCK_SYNONYMS = new LinkedHashMap<>();
    private static final Map<String, String> ITEM_SYNONYMS = new LinkedHashMap<>();

    static {
        BLOCK_SYNONYMS.put("石头", "minecraft:stone");
        BLOCK_SYNONYMS.put("原石", "minecraft:stone");
        BLOCK_SYNONYMS.put("stone", "minecraft:stone");
        BLOCK_SYNONYMS.put("泥土", "minecraft:dirt");
        BLOCK_SYNONYMS.put("dirt", "minecraft:dirt");
        BLOCK_SYNONYMS.put("木头", "minecraft:oak_log");
        BLOCK_SYNONYMS.put("原木", "minecraft:oak_log");
        BLOCK_SYNONYMS.put("wood", "minecraft:oak_log");
        BLOCK_SYNONYMS.put("铁矿石", "minecraft:iron_ore");
        BLOCK_SYNONYMS.put("铁矿", "minecraft:iron_ore");
        BLOCK_SYNONYMS.put("iron ore", "minecraft:iron_ore");
        BLOCK_SYNONYMS.put("金矿石", "minecraft:gold_ore");
        BLOCK_SYNONYMS.put("金矿", "minecraft:gold_ore");
        BLOCK_SYNONYMS.put("gold ore", "minecraft:gold_ore");
        BLOCK_SYNONYMS.put("钻石矿石", "minecraft:diamond_ore");
        BLOCK_SYNONYMS.put("钻石矿", "minecraft:diamond_ore");
        BLOCK_SYNONYMS.put("diamond ore", "minecraft:diamond_ore");
        BLOCK_SYNONYMS.put("钻石块", "minecraft:diamond_block");
        BLOCK_SYNONYMS.put("diamond block", "minecraft:diamond_block");
        BLOCK_SYNONYMS.put("工作台", "minecraft:crafting_table");
        BLOCK_SYNONYMS.put("crafting table", "minecraft:crafting_table");
        BLOCK_SYNONYMS.put("火把", "minecraft:torch");
        BLOCK_SYNONYMS.put("torch", "minecraft:torch");
        BLOCK_SYNONYMS.put("箱子", "minecraft:chest");
        BLOCK_SYNONYMS.put("chest", "minecraft:chest");
        BLOCK_SYNONYMS.put("龙祭坛", "dragonsurvival:bamboo_dragon_altar");
        BLOCK_SYNONYMS.put("dragon altar", "dragonsurvival:bamboo_dragon_altar");
        ITEM_SYNONYMS.put("面包", "minecraft:bread");
        ITEM_SYNONYMS.put("bread", "minecraft:bread");
        ITEM_SYNONYMS.put("苹果", "minecraft:apple");
        ITEM_SYNONYMS.put("apple", "minecraft:apple");
        ITEM_SYNONYMS.put("钻石剑", "minecraft:diamond_sword");
        ITEM_SYNONYMS.put("diamond sword", "minecraft:diamond_sword");
        ITEM_SYNONYMS.put("钻石镐", "minecraft:diamond_pickaxe");
        ITEM_SYNONYMS.put("diamond pickaxe", "minecraft:diamond_pickaxe");
        ITEM_SYNONYMS.put("铁剑", "minecraft:iron_sword");
        ITEM_SYNONYMS.put("iron sword", "minecraft:iron_sword");
        ITEM_SYNONYMS.put("水桶", "minecraft:water_bucket");
        ITEM_SYNONYMS.put("water bucket", "minecraft:water_bucket");
    }

    private LocalNlu() {
    }

    /** Parses one chat instruction into AUTO Puzzle task lines. */
    static List<String> parse(String input) {
        String text = normalise(input);
        List<String> tasks = new ArrayList<>();
        for (String clause : text.split("(?:然后|接着|再(?!生)|之后|并且|,|;|，|。|\\bthen\\b|\\band then\\b)")) {
            String part = clause.trim();
            if (part.isEmpty()) {
                continue;
            }
            String task = parseClause(part);
            if (task != null) {
                tasks.add(task);
            } else {
                tasks.add("log 没听懂: " + part);
            }
        }
        return tasks;
    }

    private static String parseClause(String clause) {
        String[] words = clause.split("\\s+");
        String head = words.length > 0 ? words[0] : "";
        if (COMMAND_HEADS.contains(head)) {
            return clause;
        }
        if (matches(clause, "停止", "停", "stop", "cancel", "取消")) {
            return "stop";
        }
        if (matches(clause, "创造栏", "创造模式物品栏", "open creative", "creative inventory", "打开创造")) {
            return "open_creative";
        }
        if (matches(clause, "创造模式", "creative mode", "切创造")) {
            return "creative";
        }
        if (matches(clause, "截图", "拍照", "screenshot")) {
            return "screenshot autopuzzle";
        }
        if (matches(clause, "退出", "结束", "quit", "exit")) {
            return "quit";
        }
        if (matches(clause, "村庄", "村子", "村", "village")) {
            return "nearest_village";
        }
        int[] coords = coordinates(clause);
        if (coords != null && matches(clause, "去", "走到", "前往", "过去", "移动到", "传送", "goto", "go to", "walk to", "move to")) {
            return "goto " + coords[0] + " " + coords[1] + " " + coords[2];
        }
        String block = blockIn(clause);
        if (block != null && matches(clause, "挖", "挖掘", "开采", "破坏", "mine", "dig", "break")) {
            return "mine " + block;
        }
        if (block != null && matches(clause, "放", "放置", "摆", "place", "put", "set")) {
            return "place " + block;
        }
        String item = itemIn(clause);
        if (item != null && matches(clause, "用", "使用", "吃", "喝", "use", "eat", "drink")) {
            return "use " + item;
        }
        if (item != null && matches(clause, "拿", "获取", "给我", "拾取", "pick", "grab", "get")) {
            return "pick " + item;
        }
        if (block != null) {
            return "mine " + block;
        }
        return null;
    }

    private static final List<String> COMMAND_HEADS = List.of(
            "goto", "mine", "place", "use", "pick", "wait", "log", "screenshot",
            "creative", "open_creative", "close", "quit", "stop", "chat");

    private static boolean matches(String clause, String... needles) {
        for (String needle : needles) {
            if (clause.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private static String blockIn(String clause) {
        for (Map.Entry<String, String> entry : BLOCK_SYNONYMS.entrySet()) {
            if (clause.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return registryId(clause, "minecraft:", BLOCK_SYNONYMS, true);
    }

    private static String itemIn(String clause) {
        for (Map.Entry<String, String> entry : ITEM_SYNONYMS.entrySet()) {
            if (clause.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return registryId(clause, "minecraft:", ITEM_SYNONYMS, false);
    }

    /** Last resort: turn english words into a namespaced id, e.g. "iron ore" -> minecraft:iron_ore. */
    private static String registryId(String clause, String namespace, Map<String, String> synonyms, boolean block) {
        String cleaned = clause.replaceAll("[^a-z0-9_ ]", " ").trim();
        if (cleaned.isEmpty()) {
            return null;
        }
        String candidate = cleaned.replace(' ', '_');
        try {
            var registry = block
                    ? net.minecraft.core.registries.BuiltInRegistries.BLOCK
                    : net.minecraft.core.registries.BuiltInRegistries.ITEM;
            for (String token : candidate.split("_")) {
                if (token.length() < 3) {
                    continue;
                }
            }
            var id = net.minecraft.resources.ResourceLocation.tryParse(
                    candidate.contains(":") ? candidate : namespace + candidate);
            if (id != null && registry.containsKey(id)) {
                return id.toString();
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static int[] coordinates(String clause) {
        var matcher = java.util.regex.Pattern.compile("-?\\d+").matcher(clause);
        List<Integer> numbers = new ArrayList<>();
        while (matcher.find() && numbers.size() < 3) {
            numbers.add(Integer.parseInt(matcher.group()));
        }
        if (numbers.size() == 3) {
            return new int[]{numbers.get(0), numbers.get(1), numbers.get(2)};
        }
        return null;
    }

    private static String normalise(String input) {
        return input.toLowerCase(Locale.ROOT)
                .replace('：', ':')
                .replace('（', '(')
                .replace('）', ')');
    }
}
