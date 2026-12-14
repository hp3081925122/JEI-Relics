package com.hp.jei_relics.data;

import it.hurts.sskirillss.relics.items.relics.base.data.leveling.StatData;
import it.hurts.sskirillss.relics.items.relics.base.data.leveling.misc.UpgradeOperation;
import net.minecraft.ChatFormatting;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.Nullable;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.function.Function;

// 处理 1.20.1 Relics（0.8.x）本地化键解析与能力词条成长数值区间格式化。
public final class RelicsTextHelper {
    private static final DecimalFormat FALLBACK_NUMBER = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT));

    private RelicsTextHelper() {
    }

    // 优先匹配物品自身命名空间的 tooltip 键，再回退到 tooltip.relics 前缀。
    public static @Nullable String findTooltipKey(ResourceLocation itemId, String suffix) {
        String modKey = "tooltip." + itemId.getNamespace() + "." + itemId.getPath() + "." + suffix;
        if (I18n.exists(modKey)) {
            return modKey;
        }
        if (!"relics".equals(itemId.getNamespace())) {
            String relicsKey = "tooltip.relics." + itemId.getPath() + "." + suffix;
            if (I18n.exists(relicsKey)) {
                return relicsKey;
            }
        }
        return null;
    }

    public static Component resolveName(ResourceLocation itemId, String suffix, String fallbackId) {
        String key = findTooltipKey(itemId, suffix);
        if (key != null) {
            return Component.translatable(key);
        }
        return Component.literal(humanizeId(fallbackId));
    }

    public static @Nullable Component resolveText(ResourceLocation itemId, String suffix) {
        String key = findTooltipKey(itemId, suffix);
        if (key == null) {
            return null;
        }
        return Component.translatable(key);
    }

    // 根据 StatData 的初始区间、升级运算与上下限阈值计算 0 级到满级的格式化展示文本。
    public static Component formatStatValue(ResourceLocation itemId, String abilityId, String statId, StatData stat, int maxLevel) {
        Pair<Double, Double> initial = stat.getInitialValue();
        double initMin = initial != null && initial.getKey() != null ? initial.getKey() : 0.0D;
        double initMax = initial != null && initial.getValue() != null ? initial.getValue() : initMin;

        double upgradedMin = clampThreshold(stat, applyUpgrade(initMin, stat.getUpgradeModifier(), maxLevel));
        double upgradedMax = clampThreshold(stat, applyUpgrade(initMax, stat.getUpgradeModifier(), maxLevel));
        double clampedInitMin = clampThreshold(stat, initMin);
        double clampedInitMax = clampThreshold(stat, initMax);

        String initMinText = formatStatNumber(stat.getFormatValue(), clampedInitMin);
        String initMaxText = formatStatNumber(stat.getFormatValue(), clampedInitMax);
        String maxMinText = formatStatNumber(stat.getFormatValue(), upgradedMin);
        String maxMaxText = formatStatNumber(stat.getFormatValue(), upgradedMax);

        String startPart = initMinText.equals(initMaxText) ? initMinText : (initMinText + "~" + initMaxText);
        String endPart = maxMinText.equals(maxMaxText) ? maxMaxText : (maxMinText + "~" + maxMaxText);
        String rangeText = startPart.equals(endPart) ? startPart : (startPart + "→" + endPart);

        Component coloredRange = Component.literal(rangeText).withStyle(ChatFormatting.DARK_GREEN);
        String valueKey = findTooltipKey(itemId, "ability." + abilityId + ".stat." + statId + ".value");
        if (valueKey != null) {
            return Component.translatable(valueKey, coloredRange);
        }
        return coloredRange;
    }

    private static double applyUpgrade(double base, @Nullable Pair<UpgradeOperation, Double> modifier, int levels) {
        if (modifier == null || modifier.getKey() == null || modifier.getValue() == null || levels <= 0) {
            return base;
        }
        double step = modifier.getValue();
        return switch (modifier.getKey()) {
            case ADD -> base + step * levels;
            case MULTIPLY_BASE -> base + base * step * levels;
            case MULTIPLY_TOTAL -> base * Math.pow(1.0D + step, levels);
        };
    }

    private static double clampThreshold(StatData stat, double value) {
        Pair<Double, Double> threshold = stat.getThresholdValue();
        if (threshold == null) {
            return value;
        }
        double result = value;
        if (threshold.getKey() != null && Double.isFinite(threshold.getKey())) {
            result = Math.max(result, threshold.getKey());
        }
        if (threshold.getValue() != null && Double.isFinite(threshold.getValue())) {
            result = Math.min(result, threshold.getValue());
        }
        return result;
    }

    public static String formatStatNumber(@Nullable Function<Double, ? extends Number> formatter, double value) {
        String text;
        if (formatter != null) {
            try {
                Number formatted = formatter.apply(value);
                text = formatted != null ? formatted.toString() : FALLBACK_NUMBER.format(value);
            } catch (Throwable ignored) {
                text = FALLBACK_NUMBER.format(value);
            }
        } else {
            text = FALLBACK_NUMBER.format(value);
        }
        return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
    }

    public static String humanizeId(String id) {
        if (id == null || id.isBlank()) {
            return "";
        }
        String[] parts = id.split("[_\\-]+");
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            if (!builder.isEmpty()) {
                builder.append(' ');
            }
            builder.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) {
                builder.append(part.substring(1));
            }
        }
        return builder.toString();
    }
}
