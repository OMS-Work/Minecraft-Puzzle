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
package net.neoforged.neoforge.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.crafting.IngredientBridge;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class PuzzleCreateRecipeProbe {

    private static boolean ran;

    private PuzzleCreateRecipeProbe() {
    }

    public static void runOnce() {
        if (ran || !Boolean.getBoolean("puzzle.debug.createRecipe")) {
            return;
        }
        ran = true;
        String jar = System.getProperty("puzzle.debug.createRecipeJar");
        String entryName = System.getProperty("puzzle.debug.createRecipeEntry",
                "data/create/recipe/sequenced_assembly/precision_mechanism.json");
        if (jar == null || jar.isBlank()) {
            throw new IllegalStateException("puzzle.debug.createRecipeJar is required");
        }
        ClassLoader loader = PuzzleCreateRecipeProbe.class.getClassLoader();
        String[] entries = entryName.split(",");
        try (ZipFile zip = new ZipFile(Path.of(jar).toFile())) {
            for (String one : entries) {
                probeEntry(loader, zip, one.trim());
            }
            System.out.println("[Puzzle] Create recipe probe ALL PASS entries=" + entries.length);
        } catch (Throwable failure) {
            System.out.println("[Puzzle] Create recipe probe FAILED: " + failure);
            failure.printStackTrace(System.out);
            throw new RuntimeException("Create recipe probe failed", failure);
        }
    }

    private static void probeEntry(ClassLoader loader, ZipFile zip, String entryName) throws Exception {
        System.out.println("[Puzzle] Create recipe probe: " + entryName);
        ZipEntry entry = zip.getEntry(entryName);
        if (entry == null) {
            throw new IllegalStateException("Missing recipe entry " + entryName);
        }
        JsonElement json;
        try (InputStream input = zip.getInputStream(entry);
                InputStreamReader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
            json = JsonParser.parseReader(reader);
        }
        {
            Class<?> paramsType = loader.loadClass(
                    "com.simibubi.create.content.processing.recipe.ProcessingRecipeParams");
            @SuppressWarnings("unchecked")
            MapCodec<Object> paramsCodec = (MapCodec<Object>) paramsType.getField("CODEC").get(null);
            var rawSteps = json.getAsJsonObject().getAsJsonArray("sequence");
            JsonElement firstIngredient = rawSteps.get(0).getAsJsonObject()
                    .getAsJsonArray("ingredients").get(0);
            probeCodec("single-fluid", loader.loadClass(
                    "net.neoforged.neoforge.fluids.crafting.SingleFluidIngredient"), "CODEC", firstIngredient);
            probeCodec("fluid-map", loader.loadClass(
                    "net.neoforged.neoforge.fluids.crafting.FluidIngredient"), "MAP_CODEC_NONEMPTY", firstIngredient);
            probeCodec("fluid-codec", loader.loadClass(
                    "net.neoforged.neoforge.fluids.crafting.FluidIngredient"), "CODEC", firstIngredient);
            probeCodec("sized-fluid", loader.loadClass(
                    "net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient"), "FLAT_CODEC", firstIngredient);
            probeCodec("create-sized-ingredient", loader.loadClass(
                    "com.simibubi.create.foundation.codec.CreateCodecs"), "SIZED_FLUID_INGREDIENT", firstIngredient);
            for (int i = 0; i < rawSteps.size(); i++) {
                DataResult<Object> rawDecoded = paramsCodec.codec().parse(JsonOps.INSTANCE, rawSteps.get(i));
                if (rawDecoded.error().isPresent()) {
                    throw new IllegalStateException("Raw step " + i + ": "
                            + String.valueOf(rawDecoded.error().orElse(null)));
                }
                Object params = rawDecoded.result().orElseThrow();
                var itemsField = paramsType.getDeclaredField("ingredients");
                var fluidsField = paramsType.getDeclaredField("fluidIngredients");
                itemsField.setAccessible(true);
                fluidsField.setAccessible(true);
                List<?> items = (List<?>) itemsField.get(params);
                List<?> fluids = (List<?>) fluidsField.get(params);
                System.out.println("[Puzzle] Create recipe probe raw=" + i + " items=" + items.size()
                        + " fluids=" + fluids.size() + " contents=" + describeItems(items));
            }
            Class<?> serializerType = Class.forName(
                    "com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipeSerializer",
                    true, loader);
            Object serializer = serializerType.getConstructor().newInstance();
            @SuppressWarnings("unchecked")
            MapCodec<Object> mapCodec = (MapCodec<Object>) serializerType.getMethod("codec").invoke(serializer);
            Codec<Object> codec = mapCodec.codec();
            DataResult<Object> decoded = codec.parse(JsonOps.INSTANCE, json);
            if (decoded.error().isPresent()) {
                throw new IllegalStateException(String.valueOf(decoded.error().orElse(null)));
            }
            Object assembly = decoded.result().orElseThrow();
            List<?> sequence = (List<?>) serializerType.getClassLoader()
                    .loadClass("com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe")
                    .getMethod("getSequence").invoke(assembly);
            Class<?> sequencedRecipeType = loader.loadClass(
                    "com.simibubi.create.content.processing.sequenced.SequencedRecipe");
            Class<?> processingRecipeType = loader.loadClass(
                    "com.simibubi.create.content.processing.recipe.ProcessingRecipe");
            Method getRecipe = sequencedRecipeType.getMethod("getRecipe");
            Method getIngredients = processingRecipeType.getMethod("getIngredients");
            Method getFluidIngredients = processingRecipeType.getMethod("getFluidIngredients");
            for (int i = 0; i < sequence.size(); i++) {
                Object processing = getRecipe.invoke(sequence.get(i));
                List<?> items = (List<?>) getIngredients.invoke(processing);
                List<?> fluids = (List<?>) getFluidIngredients.invoke(processing);
                System.out.println("[Puzzle] Create recipe probe sequence=" + i
                        + " items=" + items.size() + " fluids=" + fluids.size()
                        + " contents=" + describeItems(items));
                for (int j = 0; j < items.size(); j++) {
                    Object ingredient = items.get(j);
                    System.out.println("[Puzzle] Create recipe probe item[" + i + "][" + j + "]="
                            + (ingredient == null ? "null" : ingredient.getClass().getName() + " " + ingredient));
                }
                for (int j = 0; j < fluids.size(); j++) {
                    Object ingredient = fluids.get(j);
                    System.out.println("[Puzzle] Create recipe probe fluid[" + i + "][" + j + "]="
                            + (ingredient == null ? "null" : ingredient.getClass().getName() + " " + ingredient));
                }
            }
            System.out.println("[Puzzle] Create recipe probe PASS");
        }
    }

    private static void probeCodec(String name, Class<?> owner, String field, JsonElement json) throws Exception {
        var codecField = owner.getDeclaredField(field);
        codecField.setAccessible(true);
        Object codec = codecField.get(null);
        DataResult<?> result;
        if (codec instanceof MapCodec<?> mapCodec) {
            result = mapCodec.codec().parse(JsonOps.INSTANCE, json);
        } else {
            result = ((Codec<?>) codec).parse(JsonOps.INSTANCE, json);
        }
        System.out.println("[Puzzle] Create recipe probe " + name + " result="
                + result.result().orElse(null) + " error=" + result.error().orElse(null));
    }

    private static String describeItems(List<?> ingredients) {
        StringBuilder text = new StringBuilder("[");
        for (int i = 0; i < ingredients.size(); i++) {
            if (i > 0) {
                text.append(", ");
            }
            Object value = ingredients.get(i);
            if (!(value instanceof Ingredient ingredient)) {
                text.append(value);
                continue;
            }
            text.append(Arrays.toString(IngredientBridge.access(ingredient).getItems()));
        }
        return text.append(']').toString();
    }
}
