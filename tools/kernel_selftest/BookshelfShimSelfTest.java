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
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.crafting.ingredients.AbstractIngredient;
import net.minecraftforge.common.crafting.ingredients.IIngredientSerializer;
import net.minecraftforge.registries.ForgeRegistries;

import net.darkhax.bookshelf.common.api.data.conditions.ConditionType;
import net.darkhax.bookshelf.common.api.function.CachedSupplier;
import net.darkhax.bookshelf.common.api.service.Services;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.List;

public final class BookshelfShimSelfTest {

    private static int passed;
    private static int failed;

    private static void check(String name, boolean ok) {
        if (ok) {
            passed++;
            System.out.println("  ok   " + name);
        } else {
            failed++;
            System.out.println("  FAIL " + name);
        }
    }

    public static void main(String[] args) throws Exception {
        System.out.println("[bookshelf-shim] Bookshelf API fallback self-test");

        verifyServicesShape();
        verifyCachedSupplier();
        verifyConditionTypeRecord();
        verifyIngredientRegistryKey();
        verifyIngredientSerializerApi();

        System.out.println("[bookshelf-shim] " + passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void verifyServicesShape() {
        check("Services.PLATFORM non-null", Services.PLATFORM != null);
        check("Services.CONTENT_PROVIDERS is a CachedSupplier",
                Services.CONTENT_PROVIDERS instanceof CachedSupplier<?>);

        List<?> providers = Services.CONTENT_PROVIDERS.get();
        check("CONTENT_PROVIDERS.get() returns a List", providers instanceof List<?>);

        check("Services.GAMEPLAY field resolves", fieldPresent(Services.class, "GAMEPLAY"));
        check("Services.NETWORK field resolves", fieldPresent(Services.class, "NETWORK"));

        List<?> many = Services.loadMany(net.darkhax.bookshelf.common.api.registry.IContentProvider.class);
        check("Services.loadMany returns a List", many instanceof List<?>);
    }

    private static void verifyCachedSupplier() {
        CachedSupplier<String> singleton = CachedSupplier.singleton("probe");
        check("singleton holds the supplied value", "probe".equals(singleton.get()));
        check("singleton caches after get", singleton.isCached());

        CachedSupplier<Integer> lazy = CachedSupplier.cache(() -> 7);
        check("lazy supplier starts uncached", !lazy.isCached());
        check("lazy supplier resolves to 7", Integer.valueOf(7).equals(lazy.get()));
        check("lazy supplier caches after get", lazy.isCached());

        lazy.invalidate();
        check("invalidate clears the cached flag", !lazy.isCached());
    }

    private static void verifyConditionTypeRecord() {
        ResourceLocation id = ResourceLocation.parse("bookshelf:probe_condition");
        ConditionType type = new ConditionType(id, null);
        check("ConditionType.id() round-trips the ResourceLocation", id.equals(type.id()));
        check("ConditionType exposes a codec() accessor",
                accessorPresent(ConditionType.class, "codec"));
    }

    private static void verifyIngredientRegistryKey() throws Exception {
        // Vanilla registries must be bootstrapped before ForgeRegistries.<clinit> touches
        // BuiltInRegistries (same requirement as the standalone payload-channel/fluid selftests).
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();

        Field keyField = ForgeRegistries.Keys.class.getField("INGREDIENT_SERIALIZERS");
        Object key = keyField.get(null);
        check("Keys.INGREDIENT_SERIALIZERS is a ResourceKey", key instanceof net.minecraft.resources.ResourceKey<?>);
        ResourceLocation location = ((net.minecraft.resources.ResourceKey<?>) key).location();
        check("ingredient serializer registry key location",
                "forge:ingredient_serializers".equals(location.toString()));

        Field holderField = ForgeRegistries.class.getField("INGREDIENT_SERIALIZERS");
        Object holder = holderField.get(null);
        check("ForgeRegistries.INGREDIENT_SERIALIZERS holder non-null", holder != null);
        check("holder is a Supplier", holder instanceof java.util.function.Supplier<?>);
        Object supplied = holder instanceof java.util.function.Supplier<?> s ? s.get() : null;
        check("holder supplies an IForgeRegistry",
                supplied instanceof net.minecraftforge.registries.IForgeRegistry<?>);
    }

    private static void verifyIngredientSerializerApi() {
        check("IIngredientSerializer is an interface", IIngredientSerializer.class.isInterface());
        check("AbstractIngredient is abstract", Modifier.isAbstract(AbstractIngredient.class.getModifiers()));
        check("AbstractIngredient declares isSimple()",
                accessorPresent(AbstractIngredient.class, "isSimple"));
        check("AbstractIngredient declares serializer()",
                accessorPresent(AbstractIngredient.class, "serializer"));
    }

    private static boolean fieldPresent(Class<?> type, String name) {
        try {
            type.getField(name);
            return true;
        } catch (NoSuchFieldException e) {
            return false;
        }
    }

    private static boolean accessorPresent(Class<?> type, String name) {
        try {
            type.getMethod(name);
            return true;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }
}
