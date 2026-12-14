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

// 遗物能力与经验来源页面的共享测量与绘制逻辑，不依赖 JEI/EMI 特定类型。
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

        Component statsLine = recipe.synergyCount() > 0
                ? Component.translatable(
                        "jei.jei_relics.header.summary_with_synergy",
                        recipe.maxLevel(),
                        recipe.maxRank(),
                        recipe.abilities().size(),
                        recipe.synergyCount()
                )
                : Component.translatable(
                        "jei.jei_relics.header.summary",
                        recipe.maxLevel(),
                        recipe.maxRank(),
                        recipe.abilities().size()
                );
        TextWrapUtil.drawWrappedEllipsis(guiGraphics, font, statsLine, HEADER_TEXT_X, HEADER_Y + 18, HEADER_TEXT_WIDTH, 10, 0xFF9A6700, 1);

        Component containerLine = Component.translatable("jei.jei_relics.header.containers", recipe.activeContainers());
        TextWrapUtil.drawWrappedEllipsis(guiGraphics, font, containerLine, HEADER_TEXT_X, HEADER_Y + 30, HEADER_TEXT_WIDTH, 10, subColor, 1);
    }

    public static LayoutMetrics measureLayout(RelicAbilitiesRecipe recipe) {
        Font font = Minecraft.getInstance().font;
        int cursorY = 6;

        List<Integer> abilityStartYs = new ArrayList<>(recipe.abilities().size());
        for (int index = 0; index < recipe.abilities().size(); index++) {
            if (index > 0) {
                cursorY += 5;
            }
            abilityStartYs.add(cursorY);
            RelicAbilitiesRecipe.AbilityEntry ability = recipe.abilities().get(index);

            int titleTextWidth = ability.iconTexture() != null ? TEXT_WIDTH - (ICON_SIZE + 4) : TEXT_WIDTH;
            int titleLines = TextWrapUtil.lineCount(font, ability.name(), titleTextWidth);
            Component badges = buildAbilityBadges(ability);
            int headerBlockHeight = titleLines * LINE_HEIGHT;
            if (badges != null) {
                headerBlockHeight += TextWrapUtil.lineCount(font, badges, titleTextWidth) * LINE_HEIGHT;
            }
            if (ability.iconTexture() != null) {
                headerBlockHeight = Math.max(headerBlockHeight, ICON_SIZE + 2);
            }
            cursorY += headerBlockHeight + 2;

            if (ability.description() != null && !ability.description().getString().isBlank()) {
                int descLines = TextWrapUtil.lineCount(font, ability.description(), TEXT_WIDTH);
                cursorY += descLines * LINE_HEIGHT + 3;
            }

            for (RelicAbilitiesRecipe.RankModifierEntry modifier : ability.rankModifiers()) {
                Component line = formatRankModifierLine(modifier);
                int modLines = TextWrapUtil.lineCount(font, line, TEXT_WIDTH);
                cursorY += modLines * LINE_HEIGHT + 2;
            }

            if (!ability.experienceSources().isEmpty()) {
                cursorY += 11;
                for (RelicAbilitiesRecipe.ExperienceSourceEntry source : ability.experienceSources()) {
                    Component line = formatExperienceSourceLine(source);
                    int expLines = TextWrapUtil.lineCount(font, line, TEXT_WIDTH);
                    cursorY += expLines * LINE_HEIGHT + 1;
                }
                cursorY += 2;
            }
        }

        if (recipe.overview() != null && !recipe.overview().getString().isBlank()) {
            cursorY += 6;
            int lines = TextWrapUtil.lineCount(font, recipe.overview(), TEXT_WIDTH);
            cursorY += lines * LINE_HEIGHT + 2;
        }

        return new LayoutMetrics(List.copyOf(abilityStartYs), cursorY + 6);
    }

    public static void drawScrollableContent(RelicAbilitiesRecipe recipe, LayoutMetrics metrics, GuiGraphics guiGraphics) {
        Font font = Minecraft.getInstance().font;
        HpslibUiTheme.PanelTheme theme = HpslibUiTheme.current();
        int headerColor = theme.resolveHeaderTextColor(0xFF1F1F1F);
        int bodyColor = theme.resolveSectionTextColor(0xFF3A3A3A);
        int mutedColor = 0xFF5A5A5A;

        int cursorY = 6;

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

            MutableComponent title = Component.literal(ability.name().getString()).withStyle(ChatFormatting.BOLD);
            int titleLines = TextWrapUtil.drawWrapped(guiGraphics, font, title, textX, cursorY, titleTextWidth, LINE_HEIGHT, 0xFF1A5A8A, Integer.MAX_VALUE);
            int textEndY = cursorY + titleLines * LINE_HEIGHT;

            Component badges = buildAbilityBadges(ability);
            if (badges != null) {
                int badgeLines = TextWrapUtil.drawWrapped(guiGraphics, font, badges, textX, textEndY, titleTextWidth, LINE_HEIGHT, 0xFF7A4B00, Integer.MAX_VALUE);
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

            for (RelicAbilitiesRecipe.RankModifierEntry modifier : ability.rankModifiers()) {
                Component line = formatRankModifierLine(modifier);
                int modLines = TextWrapUtil.drawWrapped(guiGraphics, font, line, PAD_X, cursorY, TEXT_WIDTH, LINE_HEIGHT, bodyColor, Integer.MAX_VALUE);
                cursorY += modLines * LINE_HEIGHT + 2;
            }

            if (!ability.experienceSources().isEmpty()) {
                guiGraphics.drawString(font, Component.translatable("jei.jei_relics.ability.experience_header"), PAD_X, cursorY, headerColor, false);
                cursorY += 11;
                for (RelicAbilitiesRecipe.ExperienceSourceEntry source : ability.experienceSources()) {
                    Component line = formatExperienceSourceLine(source);
                    int expLines = TextWrapUtil.drawWrapped(guiGraphics, font, line, PAD_X, cursorY, TEXT_WIDTH, LINE_HEIGHT, bodyColor, Integer.MAX_VALUE);
                    cursorY += expLines * LINE_HEIGHT + 1;
                }
                cursorY += 2;
            }
        }

        if (recipe.overview() != null && !recipe.overview().getString().isBlank()) {
            guiGraphics.fill(PAD_X, cursorY + 2, PAD_X + TEXT_WIDTH, cursorY + 3, DIVIDER_COLOR);
            cursorY += 6;
            TextWrapUtil.drawWrapped(guiGraphics, font, recipe.overview(), PAD_X, cursorY, TEXT_WIDTH, LINE_HEIGHT, mutedColor, Integer.MAX_VALUE);
        }
    }

    public static List<Component> buildHeaderTooltipLines(RelicAbilitiesRecipe recipe) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("jei.jei_relics.tooltip.max_level", recipe.maxLevel(), recipe.maxRank()).withStyle(ChatFormatting.GOLD));
        if (recipe.initialExpCost() > 0) {
            lines.add(Component.translatable("jei.jei_relics.tooltip.initial_exp_cost", recipe.initialExpCost()).withStyle(ChatFormatting.GREEN));
        }
        lines.add(Component.translatable("jei.jei_relics.header.containers", recipe.activeContainers()).withStyle(ChatFormatting.GRAY));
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
        if (ability.requiredRank() > 0) {
            tags.add(Component.translatable("jei.jei_relics.badge.req_rank", ability.requiredRank()).withStyle(ChatFormatting.GOLD));
        }
        if (ability.maxLevel() > 0) {
            tags.add(Component.translatable("jei.jei_relics.badge.max_level", ability.maxLevel()).withStyle(ChatFormatting.DARK_GRAY));
        }
        if (ability.requiresResearch()) {
            tags.add(Component.translatable("jei.jei_relics.badge.research").withStyle(ChatFormatting.DARK_AQUA));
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

    public static Component formatRankModifierLine(RelicAbilitiesRecipe.RankModifierEntry modifier) {
        return Component.empty()
                .append(Component.translatable("jei.jei_relics.rank_modifier.prefix", modifier.requiredRank()).withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD))
                .append(Component.literal(" "))
                .append(modifier.description());
    }

    public static Component formatExperienceSourceLine(RelicAbilitiesRecipe.ExperienceSourceEntry source) {
        MutableComponent line = Component.literal("• ").withStyle(ChatFormatting.DARK_GREEN)
                .append(source.description().copy().withStyle(ChatFormatting.RESET));
        if (source.condition() != null && !source.condition().getString().isBlank()) {
            String condText = source.condition().getString().trim().replaceAll("[:：]+$", "");
            if (!condText.isEmpty()) {
                line.append(Component.literal(" [").withStyle(ChatFormatting.DARK_GRAY))
                        .append(Component.literal(condText).withStyle(ChatFormatting.DARK_RED))
                        .append(Component.literal("]").withStyle(ChatFormatting.DARK_GRAY));
            }
        }
        return line;
    }

    public record LayoutMetrics(List<Integer> abilityStartYs, int contentHeight) {
    }
}
