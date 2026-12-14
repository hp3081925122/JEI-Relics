package com.hp.jei_relics.render;

import com.hp.jei_relics.data.RelicAbilitiesRecipe;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.hp.hpslib.render.HpslibUiTheme;
import org.hp.hpslib.render.JeiScrollbarAssets;
import org.hp.hpslib.render.PanelRenderer;
import org.hp.hpslib.render.TextWrapUtil;

import java.util.ArrayList;
import java.util.List;

// 1.20.1 遗物能力与经验来源页面的共享测量与绘制逻辑，供 JEI 与 EMI 共用。
public final class RelicAbilitiesPageRenderer {
    public static final int WIDTH = 204;
    public static final int PREFERRED_HEIGHT = 200;
    public static final int MIN_HEIGHT = 122;

    public static final int HEADER_X = 4;
    public static final int HEADER_Y = 4;
    public static final int HEADER_WIDTH = 196;
    public static final int HEADER_HEIGHT = 44;
    public static final int HEADER_SLOT_X = HEADER_X + 8;
    public static final int HEADER_SLOT_Y = HEADER_Y + 13;
    public static final int HEADER_TEXT_X = HEADER_X + 32;
    public static final int HEADER_TEXT_WIDTH = HEADER_WIDTH - 38;

    public static final int CONTENT_X = 4;
    public static final int CONTENT_Y = 52;
    public static final int CONTENT_WIDTH = 196;
    public static final int CONTENT_BOTTOM_MARGIN = 4;

    public static final int VIEWPORT_INNER_WIDTH = CONTENT_WIDTH - JeiScrollbarAssets.SCROLLBAR_EXTRA_WIDTH;
    public static final int PAD_X = 6;
    public static final int TEXT_WIDTH = VIEWPORT_INNER_WIDTH - PAD_X * 2;
    public static final int LINE_HEIGHT = 10;
    private static final int ICON_SIZE = 14;
    private static final int DIVIDER_COLOR = 0x3A888888;

    private RelicAbilitiesPageRenderer() {
    }

    public static void drawHeader(RelicAbilitiesRecipe recipe, GuiGraphics guiGraphics) {
        Font font = Minecraft.getInstance().font;
        HpslibUiTheme.PanelTheme theme = HpslibUiTheme.current();
        int titleColor = theme.resolveHeaderTextColor(0xFF1F1F1F);
        int subColor = theme.resolveSectionTextColor(0xFF4A4A4A);

        PanelRenderer.drawPanel(guiGraphics, HEADER_X, HEADER_Y, HEADER_WIDTH, HEADER_HEIGHT, theme);
        Component plainTitle = Component.literal(recipe.displayName().getString());
        TextWrapUtil.drawWrappedEllipsis(guiGraphics, font, plainTitle, HEADER_TEXT_X, HEADER_Y + 6, HEADER_TEXT_WIDTH, 10, titleColor, 1);

        Component summary = Component.translatable("jei.jei_relics.header.summary", recipe.maxLevel(), recipe.abilities().size());
        TextWrapUtil.drawWrappedEllipsis(guiGraphics, font, summary, HEADER_TEXT_X, HEADER_Y + 18, HEADER_TEXT_WIDTH, 10, 0xFF9A6700, 1);

        Component expLine = Component.translatable("jei.jei_relics.header.exp_cost", recipe.initialExpCost(), recipe.expStep());
        TextWrapUtil.drawWrappedEllipsis(guiGraphics, font, expLine, HEADER_TEXT_X, HEADER_Y + 30, HEADER_TEXT_WIDTH, 10, subColor, 1);
    }

    public static LayoutMetrics measureLayout(RelicAbilitiesRecipe recipe) {
        Font font = Minecraft.getInstance().font;
        int cursorY = 6;

        if (recipe.experienceGuide() != null && !recipe.experienceGuide().getString().isBlank()) {
            cursorY += 11;
            cursorY += TextWrapUtil.lineCount(font, recipe.experienceGuide(), TEXT_WIDTH) * LINE_HEIGHT + 6;
        }

        for (int index = 0; index < recipe.abilities().size(); index++) {
            if (index > 0) {
                cursorY += 5;
            }
            RelicAbilitiesRecipe.AbilityEntry ability = recipe.abilities().get(index);
            int titleTextWidth = ability.iconTexture() != null ? TEXT_WIDTH - (ICON_SIZE + 4) : TEXT_WIDTH;
            int headerBlockHeight = TextWrapUtil.lineCount(font, ability.name(), titleTextWidth) * LINE_HEIGHT;
            Component badges = buildAbilityBadges(ability);
            if (badges != null) {
                headerBlockHeight += TextWrapUtil.lineCount(font, badges, titleTextWidth) * LINE_HEIGHT;
            }
            if (ability.iconTexture() != null) {
                headerBlockHeight = Math.max(headerBlockHeight, ICON_SIZE + 2);
            }
            cursorY += headerBlockHeight + 2;

            if (ability.description() != null && !ability.description().getString().isBlank()) {
                cursorY += TextWrapUtil.lineCount(font, ability.description(), TEXT_WIDTH) * LINE_HEIGHT + 3;
            }

            for (RelicAbilitiesRecipe.StatLine stat : ability.stats()) {
                Component line = formatStatLine(stat);
                cursorY += TextWrapUtil.lineCount(font, line, TEXT_WIDTH) * LINE_HEIGHT + 1;
            }
            if (!ability.stats().isEmpty()) {
                cursorY += 2;
            }
        }

        return new LayoutMetrics(cursorY + 6);
    }

    public static void drawScrollableContent(RelicAbilitiesRecipe recipe, LayoutMetrics metrics, GuiGraphics guiGraphics) {
        Font font = Minecraft.getInstance().font;
        HpslibUiTheme.PanelTheme theme = HpslibUiTheme.current();
        int headerColor = theme.resolveHeaderTextColor(0xFF1F1F1F);
        int bodyColor = theme.resolveSectionTextColor(0xFF3A3A3A);

        int cursorY = 6;
        if (recipe.experienceGuide() != null && !recipe.experienceGuide().getString().isBlank()) {
            guiGraphics.drawString(font, Component.translatable("jei.jei_relics.ability.experience_header"), PAD_X, cursorY, headerColor, false);
            cursorY += 11;
            int lines = TextWrapUtil.drawWrapped(guiGraphics, font, recipe.experienceGuide(), PAD_X, cursorY, TEXT_WIDTH, LINE_HEIGHT, bodyColor, Integer.MAX_VALUE);
            cursorY += lines * LINE_HEIGHT + 3;
            guiGraphics.fill(PAD_X, cursorY, PAD_X + TEXT_WIDTH, cursorY + 1, DIVIDER_COLOR);
            cursorY += 3;
        }

        for (int index = 0; index < recipe.abilities().size(); index++) {
            if (index > 0) {
                guiGraphics.fill(PAD_X, cursorY + 1, PAD_X + TEXT_WIDTH, cursorY + 2, DIVIDER_COLOR);
                cursorY += 5;
            }

            RelicAbilitiesRecipe.AbilityEntry ability = recipe.abilities().get(index);
            int textX = PAD_X;
            int titleTextWidth = TEXT_WIDTH;
            if (ability.iconTexture() != null) {
                guiGraphics.fill(PAD_X - 1, cursorY - 1, PAD_X + ICON_SIZE + 1, cursorY + ICON_SIZE + 1, 0x44000000);
                guiGraphics.blit(ability.iconTexture(), PAD_X, cursorY, 0.0F, 0.0F, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE);
                textX = PAD_X + ICON_SIZE + 4;
                titleTextWidth = TEXT_WIDTH - (ICON_SIZE + 4);
            }

            MutableComponent title = ability.name().copy().withStyle(ChatFormatting.BOLD);
            int titleLines = TextWrapUtil.drawWrapped(guiGraphics, font, title, textX, cursorY, titleTextWidth, LINE_HEIGHT, 0xFF1A5A8A, Integer.MAX_VALUE);
            int textEndY = cursorY + titleLines * LINE_HEIGHT;

            Component badges = buildAbilityBadges(ability);
            if (badges != null) {
                int badgeLines = TextWrapUtil.drawWrapped(guiGraphics, font, badges, textX, textEndY, titleTextWidth, LINE_HEIGHT, 0xFF8A5A00, Integer.MAX_VALUE);
                textEndY += badgeLines * LINE_HEIGHT;
            }

            int blockBottom = ability.iconTexture() != null
                    ? Math.max(textEndY, cursorY + ICON_SIZE + 2)
                    : textEndY;
            cursorY = blockBottom + 2;

            if (ability.description() != null && !ability.description().getString().isBlank()) {
                int descLines = TextWrapUtil.drawWrapped(guiGraphics, font, ability.description(), PAD_X, cursorY, TEXT_WIDTH, LINE_HEIGHT, bodyColor, Integer.MAX_VALUE);
                cursorY += descLines * LINE_HEIGHT + 3;
            }

            for (RelicAbilitiesRecipe.StatLine stat : ability.stats()) {
                Component line = formatStatLine(stat);
                int statLines = TextWrapUtil.drawWrapped(guiGraphics, font, line, PAD_X, cursorY, TEXT_WIDTH, LINE_HEIGHT, bodyColor, Integer.MAX_VALUE);
                cursorY += statLines * LINE_HEIGHT + 1;
            }
            if (!ability.stats().isEmpty()) {
                cursorY += 2;
            }
        }
    }

    public static List<Component> buildHeaderTooltipLines(RelicAbilitiesRecipe recipe) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("jei.jei_relics.tooltip.max_level", recipe.maxLevel()).withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("jei.jei_relics.header.exp_cost", recipe.initialExpCost(), recipe.expStep()).withStyle(ChatFormatting.GREEN));
        return lines;
    }

    private static Component buildAbilityBadges(RelicAbilitiesRecipe.AbilityEntry ability) {
        List<Component> tags = new ArrayList<>();
        if (ability.activeAbility()) {
            tags.add(Component.translatable("jei.jei_relics.badge.active").withStyle(ChatFormatting.DARK_PURPLE));
        }
        if (ability.requiredLevel() > 0) {
            tags.add(Component.translatable("jei.jei_relics.badge.req_level", ability.requiredLevel()).withStyle(ChatFormatting.GOLD));
        }
        if (ability.requiredPoints() > 1) {
            tags.add(Component.translatable("jei.jei_relics.badge.req_points", ability.requiredPoints()).withStyle(ChatFormatting.DARK_AQUA));
        }
        if (ability.maxLevel() > 0) {
            tags.add(Component.translatable("jei.jei_relics.badge.max_level", ability.maxLevel()).withStyle(ChatFormatting.DARK_GRAY));
        }
        if (tags.isEmpty()) {
            return null;
        }
        MutableComponent joined = Component.empty();
        for (int i = 0; i < tags.size(); i++) {
            if (i > 0) {
                joined.append(Component.literal(" · ").withStyle(ChatFormatting.GRAY));
            }
            joined.append(tags.get(i));
        }
        return joined;
    }

    private static Component formatStatLine(RelicAbilitiesRecipe.StatLine stat) {
        return Component.literal("• ").withStyle(ChatFormatting.DARK_AQUA)
                .append(stat.title().copy().withStyle(ChatFormatting.RESET))
                .append(Component.literal(" "))
                .append(stat.value());
    }

    public record LayoutMetrics(int contentHeight) {
    }
}
