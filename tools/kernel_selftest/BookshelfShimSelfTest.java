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
 *
 * Self-test for the Bookshelf API fallback shim (forge-w2-15).
 *
 * Before (baseline 6b38d8b5): Services carried only a minimal fallback shape and
 * lacked the CONTENT_PROVIDERS cached field; the condition type record used a
 * plain String id; ForgeRegistries had no ingredient-serializer registry key.
 * This test pins the after-shape so a later refactor cannot silently drop the
 * symbols the Bookshelf 21.1.60 sample resolves against on the dedicated-server
 * bootstrap path.
 *
 * Run: java -cp build/classes:libs/* tools/kernel_selftest/BookshelfShimSelfTest.java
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
