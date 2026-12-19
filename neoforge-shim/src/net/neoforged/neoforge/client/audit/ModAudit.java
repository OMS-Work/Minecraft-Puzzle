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
package net.neoforged.neoforge.client.audit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** In-client audit of every registered item / block / entity (debug aid, read-only). */
public final class ModAudit {

    private ModAudit() {
    }

    public static void run(String outDir) {
        Path dir = Path.of(outDir);
        try {
            Files.createDirectories(dir);
        } catch (IOException failure) {
            System.out.println("[Puzzle] audit: cannot create " + dir + ": " + failure);
            return;
        }
        itemAudit(dir.resolve("items.csv"));
        blockAudit(dir.resolve("blocks.csv"));
        entityAudit(dir.resolve("entities.csv"));
        System.out.println("[Puzzle] audit: done -> " + dir);
    }

    private static void itemAudit(Path file) {
        Minecraft minecraft = Minecraft.getInstance();
        var models = minecraft.getModelManager();
        BakedModel missing = models.getMissingModel();
        StringBuilder csv = new StringBuilder("id,class,ok,stack,empty,name,tooltip,block,missing_model,error\n");
        Map<String, Integer> errors = new LinkedHashMap<>();
        int total = 0;
        int bad = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            total++;
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            List<String> problems = new ArrayList<>();
            String error = "";
            boolean stackOk = true;
            boolean empty = false;
            boolean nameOk = true;
            boolean tooltipOk = true;
            boolean blockOk = true;
            boolean modelMissing = false;
            try {
                ItemStack stack = new ItemStack(item);
                empty = stack.isEmpty();
                if (empty) {
                    problems.add("stack-empty");
                }
                try {
                    Component name = stack.getHoverName();
                    if (name == null || name.getString().isEmpty()) {
                        problems.add("blank-name");
                        nameOk = false;
                    }
                } catch (Throwable failure) {
                    nameOk = false;
                    problems.add("name-error:" + failure.getClass().getSimpleName() + ":" + brief(failure));
                }
                try {
                    List<Component> lines = stack.getTooltipLines(Item.TooltipContext.EMPTY,
                            minecraft.player, TooltipFlag.Default.NORMAL);
                    if (lines.isEmpty()) {
                        problems.add("empty-tooltip");
                        tooltipOk = false;
                    }
                } catch (Throwable failure) {
                    tooltipOk = false;
                    problems.add("tooltip-error:" + failure.getClass().getSimpleName() + ":" + brief(failure));
                }
                if (item instanceof BlockItem blockItem) {
                    Block block = blockItem.getBlock();
                    if (block == null) {
                        blockOk = false;
                        problems.add("null-block");
                    } else {
                        try {
                            block.defaultBlockState();
                        } catch (Throwable failure) {
                            blockOk = false;
                            problems.add("defstate-error:" + failure.getClass().getSimpleName());
                        }
                        if (block.asItem() != item) {
                            problems.add("by-block-missing:" + BuiltInRegistries.ITEM.getKey(block.asItem()));
                        }
                    }
                }
                try {
                    BakedModel model = minecraft.getItemRenderer().getModel(stack, null, null, 0);
                    if (model == missing) {
                        modelMissing = true;
                        problems.add("missing-model");
                    }
                } catch (Throwable failure) {
                    modelMissing = true;
                    problems.add("model-error:" + failure.getClass().getSimpleName());
                }
            } catch (Throwable failure) {
                stackOk = false;
                error = failure.getClass().getSimpleName() + ": " + failure.getMessage();
                problems.add("stack-error");
            }
            if (!problems.isEmpty()) {
                bad++;
                for (String problem : problems) {
                    errors.merge(problem, 1, Integer::sum);
                }
            }
            csv.append(id).append(',').append(item.getClass().getName()).append(',')
                    .append(problems.isEmpty() ? "yes" : "no").append(',')
                    .append(stackOk).append(',').append(empty).append(',')
                    .append(nameOk).append(',').append(tooltipOk).append(',')
                    .append(blockOk).append(',').append(modelMissing).append(',')
                    .append(escape(String.join(";", problems) + (error.isEmpty() ? "" : ";" + error)))
                    .append('\n');
            if (total % 2000 == 0) {
                System.out.println("[Puzzle] audit: items " + total + " bad=" + bad);
            }
        }
        write(file, csv);
        System.out.println("[Puzzle] audit items: " + total + " items, " + bad + " with problems");
        errors.forEach((key, count) -> System.out.println("[Puzzle] audit item problem " + key + " x" + count));
    }

    private static void blockAudit(Path file) {
        StringBuilder csv = new StringBuilder("id,class,ok,air,error\n");
        int total = 0;
        int bad = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            total++;
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            String problem = "";
            try {
                var state = block.defaultBlockState();
                if (state == null) {
                    problem = "null-state";
                }
                block.asItem();
            } catch (Throwable failure) {
                problem = failure.getClass().getSimpleName() + ": " + failure.getMessage();
            }
            if (!problem.isEmpty()) {
                bad++;
            }
            csv.append(id).append(',').append(block.getClass().getName()).append(',')
                    .append(problem.isEmpty() ? "yes" : "no").append(',')
                    .append(block.defaultBlockState().isAir()).append(',')
                    .append(escape(problem)).append('\n');
        }
        write(file, csv);
        System.out.println("[Puzzle] audit blocks: " + total + " blocks, " + bad + " with problems");
    }

    private static void entityAudit(Path file) {
        Minecraft minecraft = Minecraft.getInstance();
        StringBuilder csv = new StringBuilder("id,class,ok,error\n");
        int total = 0;
        int bad = 0;
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            total++;
            ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            String problem = "";
            try {
                if (minecraft.level != null) {
                    var entity = type.create(minecraft.level);
                    if (entity == null) {
                        problem = "create-null";
                    } else {
                        entity.discard();
                    }
                }
                type.getDimensions();
            } catch (Throwable failure) {
                problem = failure.getClass().getSimpleName() + ": " + failure.getMessage();
            }
            if (!problem.isEmpty()) {
                bad++;
            }
            csv.append(id).append(',').append(type.getClass().getName()).append(',')
                    .append(problem.isEmpty() ? "yes" : "no").append(',')
                    .append(escape(problem)).append('\n');
        }
        write(file, csv);
        System.out.println("[Puzzle] audit entities: " + total + " entities, " + bad + " with problems");
    }

    private static String brief(Throwable failure) {
        String message = failure.getMessage();
        if (message == null) {
            return failure.getClass().getName();
        }
        int newline = message.indexOf('\n');
        return (newline < 0 ? message : message.substring(0, newline)).replace(',', ' ');
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        return '"' + value.replace("\"", "'").replace('\n', ' ') + '"';
    }

    private static void write(Path file, StringBuilder content) {
        try {
            Files.writeString(file, content.toString());
        } catch (IOException failure) {
            System.out.println("[Puzzle] audit: cannot write " + file + ": " + failure);
        }
    }
}
