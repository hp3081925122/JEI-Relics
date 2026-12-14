package com.hp.jei_relics.data;

import it.hurts.sskirillss.relics.api.relic_containers.RelicContainer;
import it.hurts.sskirillss.relics.api.relics.abilities.stats.AbilityStatTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.stats.misc.InitialValue;
import it.hurts.sskirillss.relics.api.relics.abilities.stats.misc.TargetValue;
import it.hurts.sskirillss.relics.api.relics.abilities.stats.misc.ThresholdValue;
import it.hurts.sskirillss.relics.api.relics.synergies.stats.SynergyStatTemplate;
import it.hurts.sskirillss.relics.init.RelicsRelicContainers;
import net.minecraft.ChatFormatting;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

// 处理 Relics 能力、协同与成长数值的本地化键解析和紧凑数值区间格式化。
public final class RelicsTextHelper {
    private static final DecimalFormat FALLBACK_NUMBER = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT));

    private RelicsTextHelper() {
    }

    // 优先匹配 Relics 标准描述键（兼容本体与遵循官方规范的附属），其次回退到模组命名空间与旧式 tooltip 键。
    public static @Nullable String findDescriptionKey(ResourceLocation itemId, String suffix) {
        String relicsKey = "relics.description." + itemId.getPath() + "." + suffix;
        if (I18n.exists(relicsKey)) {
            return relicsKey;
        }
        if (!"relics".equals(itemId.getNamespace())) {
            String modKey = itemId.getNamespace() + ".description." + itemId.getPath() + "." + suffix;
            if (I18n.exists(modKey)) {
                return modKey;
            }
        }
        String legacyRelicsKey = "tooltip.relics." + itemId.getPath() + "." + suffix;
        if (I18n.exists(legacyRelicsKey)) {
            return legacyRelicsKey;
        }
        if (!"relics".equals(itemId.getNamespace())) {
            String legacyModKey = "tooltip." + itemId.getNamespace() + "." + itemId.getPath() + "." + suffix;
            if (I18n.exists(legacyModKey)) {
                return legacyModKey;
            }
        }
        return null;
    }

    public static Component resolveName(ResourceLocation itemId, String suffix, String fallbackId) {
        String key = findDescriptionKey(itemId, suffix);
        if (key != null) {
            return Component.translatable(key);
        }
        return Component.literal(humanizeId(fallbackId));
    }

    public static @Nullable Component resolveFormattedDescription(ResourceLocation itemId, String suffix, Object[] args) {
        String key = findDescriptionKey(itemId, suffix);
        if (key == null) {
            return null;
        }
        return Component.translatable(key, args);
    }

    // 格式化能力词条的初始区间与满级目标值，直接嵌入技能描述占位符中。
    public static Component formatAbilityStatRange(AbilityStatTemplate stat) {
        InitialValue initial = stat.getInitialValue();
        TargetValue target = stat.getTargetValue();
        double rawInitMin = initial != null ? initial.getMinValue() : 0.0D;
        double rawInitMax = initial != null ? initial.getMaxValue() : rawInitMin;
        double rawTarget = target != null ? target.getTargetValue() : rawInitMax;

        double resolvedMin = safeResolveAbilityStat(stat, rawInitMin);
        double resolvedMax = safeResolveAbilityStat(stat, rawInitMax);
        double resolvedTarget = safeResolveAbilityStat(stat, rawTarget);

        String minText = formatStatNumber(stat.getFormatValue(), resolvedMin);
        String maxText = formatStatNumber(stat.getFormatValue(), resolvedMax);
        String targetText = formatStatNumber(stat.getFormatValue(), resolvedTarget);

        String range;
        if (minText.equals(maxText)) {
            range = minText.equals(targetText) ? minText : (minText + "→" + targetText);
        } else {
            range = maxText.equals(targetText)
                    ? (minText + "~" + maxText)
                    : (minText + "~" + maxText + "→" + targetText);
        }
        return Component.literal("[" + range + "]").withStyle(ChatFormatting.DARK_GREEN);
    }

    // 格式化协同词条的最低与最高阈值区间。
    public static Component formatSynergyStatRange(SynergyStatTemplate stat) {
        ThresholdValue threshold = stat.getThresholdValue();
        double rawMin = threshold != null ? threshold.getMinValue() : 0.0D;
        double rawMax = threshold != null ? threshold.getMaxValue() : rawMin;

        double resolvedMin = safeResolveSynergyStat(stat, rawMin);
        double resolvedMax = safeResolveSynergyStat(stat, rawMax);

        String minText = formatStatNumber(stat.getFormatValue(), resolvedMin);
        String maxText = formatStatNumber(stat.getFormatValue(), resolvedMax);
        String range = minText.equals(maxText) ? minText : (minText + "→" + maxText);
        return Component.literal("[" + range + "]").withStyle(ChatFormatting.DARK_AQUA);
    }

    private static double safeResolveAbilityStat(AbilityStatTemplate stat, double value) {
        try {
            return stat.resolveValue(value);
        } catch (Throwable ignored) {
            return value;
        }
    }

    private static double safeResolveSynergyStat(SynergyStatTemplate stat, double value) {
        try {
            return stat.resolveValue(value);
        } catch (Throwable ignored) {
            return value;
        }
    }

    // 复用 Relics 词条自身的 formatValue，并按官方逻辑剥离无意义的 .0 后缀。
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
        return stripTrailingZero(text);
    }

    public static String formatPlainNumber(double value) {
        return stripTrailingZero(FALLBACK_NUMBER.format(value));
    }

    private static String stripTrailingZero(String text) {
        if (text.endsWith(".0")) {
            return text.substring(0, text.length() - 2);
        }
        return text;
    }

    // 把 Relics 的活跃容器列表转为简明中文/英文标签。
    public static Component formatActiveContainers(List<RelicContainer> containers) {
        if (containers == null || containers.isEmpty()) {
            return Component.translatable("jei.jei_relics.container.any");
        }
        MutableComponent result = Component.empty();
        boolean first = true;
        for (RelicContainer container : containers) {
            if (container == null) {
                continue;
            }
            Component label;
            if (container == RelicsRelicContainers.CURIOS.get()) {
                label = Component.translatable("jei.jei_relics.container.curios");
            } else if (container == RelicsRelicContainers.INVENTORY.get()) {
                label = Component.translatable("jei.jei_relics.container.inventory");
            } else if (container == RelicsRelicContainers.HANDS.get()) {
                label = Component.translatable("jei.jei_relics.container.hands");
            } else {
                label = Component.literal(humanizeId(container.getClass().getSimpleName().replace("RelicContainer", "")));
            }
            if (!first) {
                result.append(Component.literal(" / "));
            }
            result.append(label);
            first = false;
        }
        return first ? Component.translatable("jei.jei_relics.container.any") : result;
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
