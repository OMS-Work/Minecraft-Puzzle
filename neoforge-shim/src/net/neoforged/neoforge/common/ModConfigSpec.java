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
package net.neoforged.neoforge.common;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.core.ConfigSpec;
import com.electronwill.nightconfig.core.UnmodifiableCommentedConfig;
import com.electronwill.nightconfig.core.UnmodifiableConfig;
import net.neoforged.fml.config.IConfigSpec;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** ModConfigSpec backed by nightconfig's {@link ConfigSpec}: default values are kept in memory and can be written into a nightconfig {@code CommentedConfig} with {@link #correct}. */
public class ModConfigSpec implements IConfigSpec {

    private final List<ConfigValue<?>> values;
    private final ConfigSpec spec;

    private ModConfigSpec(List<ConfigValue<?>> values, ConfigSpec spec) {
        this.values = values;
        this.spec = spec;
    }

    public boolean isLoaded() {
        return true;
    }

    @Override
    public boolean isEmpty() {
        return values.isEmpty();
    }

    @Override
    public void acceptConfig(IConfigSpec.ILoadedConfig loadedConfig) {
    }

    /** NeoForge semantics: the config tree whose leaves are the {@link ConfigValue} handles (Aether's {@code ConfigSerializationUtil.deserialize} casts {@code getValues().get(path)} to {@code ConfigValue};… */
    public UnmodifiableConfig getValues() {
        Config out = Config.inMemory();
        for (ConfigValue<?> value : values) {
            out.set(value.getPath(), value);
        }
        return out;
    }

    /** NeoForge semantics: the spec tree whose leaves are {@link ValueSpec} (Moonlight reads {@code getSpec().get(path)} and casts to {@code ValueSpec}). */
    public UnmodifiableConfig getSpec() {
        Config out = Config.inMemory();
        for (ConfigValue<?> value : values) {
            out.set(value.getPath(), value.getSpec());
        }
        return out;
    }

    public List<ConfigValue<?>> values() {
        return values;
    }

    public void save() {
    }

    @Override
    public void correct(CommentedConfig config) {
        correct(config, (action, path, incorrectValue, correctedValue) -> {
        }, null);
    }

    /** Nightconfig's 3-argument correction entry point: fills missing values and fixes invalid ones according to the definitions registered through {@link Builder}. */
    public int correct(CommentedConfig config, ConfigSpec.CorrectionListener listener,
                       ConfigSpec.CorrectionListener secondListener) {
        return spec.correct(config, listener);
    }

    @Override
    public boolean isCorrect(CommentedConfig config) {
        return spec.isCorrect(config);
    }

    @Override
    public boolean isCorrect(UnmodifiableCommentedConfig config) {
        if (config instanceof Config c) {
            return spec.isCorrect(c);
        }
        return true;
    }

    /** Restart requirement of a config value. */
    public enum RestartType {
        NONE, WORLD, GAME
    }

    /** Numeric range used by config screens. */
    public static class Range<V extends Comparable<? super V>> {
        private final V min;
        private final V max;

        private Range(V min, V max) {
            this.min = min;
            this.max = max;
        }

        public V getMin() {
            return min;
        }

        public V getMax() {
            return max;
        }

        public static Range<Integer> of(int min, int max) {
            return new Range<>(min, max);
        }

        public static Range<Long> of(long min, long max) {
            return new Range<>(min, max);
        }

        public static Range<Double> of(double min, double max) {
            return new Range<>(min, max);
        }
    }

    public static class Builder {

        private final List<String> path = new ArrayList<>();
        private final List<ConfigValue<?>> values = new ArrayList<>();
        private final ConfigSpec spec = new ConfigSpec();
        private String nextComment;
        private String nextTranslation;
        private RestartType nextRestart = RestartType.NONE;

        public Builder comment(String comment) {
            this.nextComment = comment;
            return this;
        }

        public Builder comment(String... comment) {
            this.nextComment = comment == null ? null : String.join("\n", comment);
            return this;
        }

        public Builder translation(String translation) {
            this.nextTranslation = translation;
            return this;
        }

        /** Attaches the pending comment/translation/restart metadata to a freshly defined value. */
        private <T> ConfigValue<T> attach(ConfigValue<T> value) {
            value.spec = new ValueSpec(value.getPath(), value.getDefault(), null,
                    nextComment, nextTranslation, nextRestart);
            nextComment = null;
            nextTranslation = null;
            nextRestart = RestartType.NONE;
            return value;
        }

        public Builder push(String node) {
            path.add(node);
            return this;
        }

        public Builder pop() {
            if (!path.isEmpty()) {
                path.remove(path.size() - 1);
            }
            return this;
        }

        public Builder pop(int count) {
            for (int i = 0; i < count; i++) {
                pop();
            }
            return this;
        }

        public Builder push(List<String> path) {
            this.path.addAll(path);
            return this;
        }

        public Builder worldRestart() {
            this.nextRestart = RestartType.WORLD;
            return this;
        }

        public Builder gameRestart() {
            this.nextRestart = RestartType.GAME;
            return this;
        }

        /** Splits a dotted key into path segments appended to the current path. */
        private List<String> pathOf(String key) {
            List<String> full = new ArrayList<>(path);
            if (key != null && !key.isEmpty()) {
                for (String part : key.split("\\.")) {
                    if (!part.isEmpty()) {
                        full.add(part);
                    }
                }
            }
            return full;
        }

        private List<String> pathOf(List<String> key) {
            List<String> full = new ArrayList<>(path);
            if (key != null) {
                full.addAll(key);
            }
            return full;
        }

        /** Registers the default with the backing nightconfig spec so correct() can fill it in. */
        private void register(List<String> full, Object defaultValue) {
            if (defaultValue != null) {
                spec.define(full, defaultValue);
            }
        }

        private <T> ConfigValue<T> add(String key, T defaultValue) {
            List<String> full = pathOf(key);
            register(full, defaultValue);
            ConfigValue<T> value = new ConfigValue<>(full, defaultValue);
            values.add(attach(value));
            return value;
        }

        private <T> ConfigValue<T> add(List<String> key, T defaultValue) {
            List<String> full = pathOf(key);
            register(full, defaultValue);
            ConfigValue<T> value = new ConfigValue<>(full, defaultValue);
            values.add(attach(value));
            return value;
        }

        public BooleanValue define(String key, boolean defaultValue) {
            List<String> full = pathOf(key);
            register(full, defaultValue);
            BooleanValue value = new BooleanValue(full, defaultValue);
            values.add(attach(value));
            return value;
        }

        public <T extends Enum<T>> EnumValue<T> defineEnum(String key, T defaultValue) {
            List<String> full = pathOf(key);
            register(full, defaultValue);
            EnumValue<T> value = new EnumValue<>(full, defaultValue);
            values.add(attach(value));
            return value;
        }

        public <T extends Enum<T>> EnumValue<T> defineEnum(String key, T defaultValue,
                                                          Predicate<Object> validator) {
            return defineEnum(key, defaultValue);
        }

        @SafeVarargs
        public final <T extends Enum<T>> EnumValue<T> defineEnum(String key, T defaultValue,
                                                                T... allowed) {
            return defineEnum(key, defaultValue);
        }

        public <T> ConfigValue<T> define(String key, T defaultValue) {
            return add(key, defaultValue);
        }

        public <T> ConfigValue<T> define(String key, Supplier<T> defaultSupplier,
                                         Predicate<Object> validator) {
            return add(key, defaultSupplier.get());
        }

        public <T> ConfigValue<T> define(List<String> key, T defaultValue) {
            return add(key, defaultValue);
        }

        public <T> ConfigValue<T> define(List<String> key, Supplier<T> defaultSupplier,
                                         Predicate<Object> validator, Class<? extends T> clazz) {
            return add(key, defaultSupplier.get());
        }

        public IntValue defineInRange(String key, int defaultValue, int min, int max) {
            List<String> full = pathOf(key);
            register(full, defaultValue);
            IntValue value = new IntValue(full, defaultValue, Range.of(min, max));
            values.add(attach(value));
            return value;
        }

        public LongValue defineInRange(String key, long defaultValue, long min, long max) {
            List<String> full = pathOf(key);
            register(full, defaultValue);
            LongValue value = new LongValue(full, defaultValue, Range.of(min, max));
            values.add(attach(value));
            return value;
        }

        public DoubleValue defineInRange(String key, double defaultValue, double min, double max) {
            List<String> full = pathOf(key);
            register(full, defaultValue);
            DoubleValue value = new DoubleValue(full, defaultValue, Range.of(min, max));
            values.add(attach(value));
            return value;
        }

        public <V extends Comparable<? super V>> ConfigValue<V> defineInRange(
                String key, V defaultValue, V min, V max, Class<V> type) {
            return add(key, defaultValue);
        }

        public <T> ConfigValue<T> defineInList(String key, T defaultValue, Collection<? extends T> allowed) {
            return add(key, defaultValue);
        }

        public <T> ConfigValue<T> define(String key, T defaultValue, Predicate<Object> validator) {
            List<String> full = pathOf(key);
            register(full, defaultValue);
            ConfigValue<T> value = new ConfigValue<>(full, defaultValue);
            values.add(attach(value));
            return value;
        }

        public <T> ConfigValue<List<? extends T>> defineList(String key, List<? extends T> defaultValue,
                                                             Supplier<T> elementSupplier,
                                                             Predicate<Object> validator) {
            return add(key, defaultValue);
        }

        public <T> ConfigValue<List<? extends T>> defineList(String key, Supplier<List<? extends T>> defaultValue,
                                                             Supplier<T> elementSupplier,
                                                             Predicate<Object> validator) {
            return add(key, defaultValue.get());
        }

        public <T> ConfigValue<List<? extends T>> defineList(String key, Supplier<List<? extends T>> defaultValue,
                                                             Predicate<Object> elementValidator) {
            return add(key, defaultValue.get());
        }

        public <T> ConfigValue<List<? extends T>> defineList(String key, List<? extends T> defaultValue,
                                                             Predicate<Object> elementValidator) {
            return add(key, defaultValue);
        }

        public <T> ConfigValue<List<? extends T>> defineListAllowEmpty(
                String key, Supplier<List<? extends T>> defaultValue,
                Supplier<T> elementSupplier,
                Predicate<Object> validator) {
            return add(key, defaultValue.get());
        }

        public <T> ConfigValue<List<? extends T>> defineListAllowEmpty(
                String key, List<? extends T> defaultValue,
                Predicate<Object> elementValidator) {
            return add(key, defaultValue);
        }

        public <T> ConfigValue<List<? extends T>> defineListAllowEmpty(
                String key, List<? extends T> defaultValue,
                Supplier<T> elementSupplier,
                Predicate<Object> elementValidator) {
            return add(key, defaultValue);
        }

        public <T> ConfigValue<List<? extends T>> defineListAllowEmpty(
                String key, Supplier<List<? extends T>> defaultValue,
                Predicate<Object> elementValidator) {
            return add(key, defaultValue.get());
        }

        public <T> ConfigValue<List<? extends T>> defineListAllowEmpty(
                List<String> key, Supplier<List<? extends T>> defaultValue,
                Predicate<Object> elementValidator) {
            return add(key, defaultValue.get());
        }

        public <T> ConfigValue<List<? extends T>> defineList(
                List<String> key, Supplier<List<? extends T>> defaultValue,
                Supplier<T> elementSupplier,
                Predicate<Object> validator, Range<?> range) {
            return add(key, defaultValue.get());
        }

        public <T> org.apache.commons.lang3.tuple.Pair<T, ModConfigSpec> configure(
                java.util.function.Function<Builder, T> consumer) {
            T value = consumer.apply(this);
            return org.apache.commons.lang3.tuple.Pair.of(value, build());
        }

        public ModConfigSpec build() {
            return new ModConfigSpec(new ArrayList<>(values), spec);
        }
    }

    public static class ConfigValue<T> implements Supplier<T> {

        private final List<String> path;
        private final T defaultValue;
        private volatile T value;
        ValueSpec spec;

        ConfigValue(List<String> path, T defaultValue) {
            this.path = path;
            this.defaultValue = defaultValue;
            this.spec = new ValueSpec(path, defaultValue, null, null, null);
        }

        public List<String> getPath() {
            return path;
        }

        @Override
        public T get() {
            T current = value;
            return current != null ? current : defaultValue;
        }

        public T getRaw() {
            return get();
        }

        public T getDefault() {
            return defaultValue;
        }

        public void set(T newValue) {
            this.value = newValue;
        }

        public void clearCache() {
            this.value = null;
        }

        public void save() {
        }

        public Builder next() {
            return new Builder();
        }

        public ValueSpec getSpec() {
            return spec != null ? spec : new ValueSpec(path, defaultValue, null, null, null);
        }
    }

    public static class ValueSpec {
        private final List<String> path;
        private final Object defaultValue;
        private final Range<?> range;
        private final String comment;
        private final String translationKey;
        private final RestartType restartType;

        public ValueSpec(List<String> path) {
            this(path, null, null, null, null, RestartType.NONE);
        }

        public ValueSpec(List<String> path, Object defaultValue, Range<?> range,
                         String comment, String translationKey) {
            this(path, defaultValue, range, comment, translationKey, RestartType.NONE);
        }

        public ValueSpec(List<String> path, Object defaultValue, Range<?> range,
                         String comment, String translationKey, RestartType restartType) {
            this.path = path;
            this.defaultValue = defaultValue;
            this.range = range;
            this.comment = comment;
            this.translationKey = translationKey;
            this.restartType = restartType == null ? RestartType.NONE : restartType;
        }

        public RestartType restartType() {
            return restartType;
        }

        public List<String> getPath() {
            return path;
        }

        public Object getDefault() {
            return defaultValue;
        }

        public Range<?> getRange() {
            return range;
        }

        public String getComment() {
            return comment;
        }

        public String getTranslationKey() {
            return translationKey;
        }

        public boolean test(Object value) {
            return true;
        }
    }

    public static class BooleanValue extends ConfigValue<Boolean> {
        BooleanValue(List<String> path, Boolean defaultValue) {
            super(path, defaultValue);
        }

        public boolean getAsBoolean() {
            return Boolean.TRUE.equals(get());
        }
    }

    public static class IntValue extends ConfigValue<Integer> {
        private final Range<Integer> range;

        IntValue(List<String> path, Integer defaultValue, Range<Integer> range) {
            super(path, defaultValue);
            this.range = range;
        }

        public int getAsInt() {
            Integer current = get();
            return current != null ? current : 0;
        }

        @Override
        public ValueSpec getSpec() {
            return new ValueSpec(getPath(), getDefault(), range, null, null);
        }
    }

    public static class LongValue extends ConfigValue<Long> {
        private final Range<Long> range;

        LongValue(List<String> path, Long defaultValue, Range<Long> range) {
            super(path, defaultValue);
            this.range = range;
        }

        public long getAsLong() {
            Long current = get();
            return current != null ? current : 0L;
        }

        @Override
        public ValueSpec getSpec() {
            return new ValueSpec(getPath(), getDefault(), range, null, null);
        }
    }

    public static class DoubleValue extends ConfigValue<Double> {
        private final Range<Double> range;

        DoubleValue(List<String> path, Double defaultValue, Range<Double> range) {
            super(path, defaultValue);
            this.range = range;
        }

        public double getAsDouble() {
            Double current = get();
            return current != null ? current : 0.0D;
        }

        @Override
        public ValueSpec getSpec() {
            return new ValueSpec(getPath(), getDefault(), range, null, null);
        }
    }

    public static class EnumValue<T extends Enum<T>> extends ConfigValue<T> {
        EnumValue(List<String> path, T defaultValue) {
            super(path, defaultValue);
        }
    }
}
