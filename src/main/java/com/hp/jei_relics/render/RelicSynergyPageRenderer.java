package com.hp.jei_relics.render;

import com.hp.jei_relics.data.RelicAbilitiesRecipe;
import com.hp.jei_relics.data.RelicSynergyRecipe;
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

// 遗物协同联动页面的共享测量与绘制逻辑，不依赖 JEI/EMI 特定类型。
public final class RelicSynergyPageRenderer {
    public static final int WIDTH = 204;
    public static final int PREFERRED_HEIGHT = 184;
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
    public static final int PARTNER_GRID_COLUMNS = 8;
    public static final int PARTNER_GRID_LEFT = PAD_X;
    private static final int SYNERGY_ICON_SIZE = 12;

    private RelicSynergyPageRenderer() {
    }

    public static void drawHeader(RelicSynergyRecipe recipe, GuiGraphics guiGraphics) {
        Font font = Minecraft.getInstance().font;
        HpslibUiTheme.PanelTheme theme = HpslibUiTheme.current();
        int titleColor = theme.resolveHeaderTextColor(0xFF1F1F1F);
        int subColor = theme.resolveSectionTextColor(0xFF4A4A4A);

        PanelRenderer.drawPanel(guiGraphics, HEADER_X, HEADER_Y, HEADER_WIDTH, HEADER_HEIGHT, theme);

        int titleX = HEADER_TEXT_X;
        int titleWidth = HEADER_TEXT_WIDTH;
        if (recipe.iconTexture() != null) {
            guiGraphics.blit(recipe.iconTexture(), HEADER_TEXT_X, HEADER_Y + 5, 0.0F, 0.0F, SYNERGY_ICON_SIZE, SYNERGY_ICON_SIZE, SYNERGY_ICON_SIZE, SYNERGY_ICON_SIZE);
            titleX = HEADER_TEXT_X + SYNERGY_ICON_SIZE + 4;
            titleWidth = HEADER_TEXT_WIDTH - (SYNERGY_ICON_SIZE + 4);
        }

        Component plainSynergy = Component.literal(recipe.synergyName().getString());
        TextWrapUtil.drawWrappedEllipsis(guiGraphics, font, plainSynergy, titleX, HEADER_Y + 6, titleWidth, 10, titleColor, 1);

        Component ownerLine = Component.translatable("jei.jei_relics.synergy.owner", Component.literal(recipe.ownerName().getString()));
        TextWrapUtil.drawWrappedEllipsis(guiGraphics, font, ownerLine, HEADER_TEXT_X, HEADER_Y + 18, HEADER_TEXT_WIDTH, 10, 0xFF7A4B00, 1);

        Component partnerCountLine = Component.translatable("jei.jei_relics.synergy.partner_count", recipe.partners().size());
        TextWrapUtil.drawWrappedEllipsis(guiGraphics, font, partnerCountLine, HEADER_TEXT_X, HEADER_Y + 30, HEADER_TEXT_WIDTH, 10, subColor, 1);
    }

    public static LayoutMetrics measureLayout(RelicSynergyRecipe recipe) {
        Font font = Minecraft.getInstance().font;
        int partnersHeaderY = 6;
        int partnersGridY = partnersHeaderY + 12;
        int partnerRows = recipe.partners().isEmpty()
                ? 1
                : (recipe.partners().size() + PARTNER_GRID_COLUMNS - 1) / PARTNER_GRID_COLUMNS;
        int cursorY = recipe.partners().isEmpty()
                ? partnersGridY + LINE_HEIGHT + 4
                : partnersGridY + partnerRows * 18 + 6;

        int conditionsHeaderY = cursorY;
        cursorY += 12;
        List<Component> conditionLines = buildConditionSummaryLines(recipe);
        if (conditionLines.isEmpty()) {
            cursorY += TextWrapUtil.lineCount(font, Component.translatable("jei.jei_relics.synergy.no_extra_condition"), TEXT_WIDTH) * LINE_HEIGHT + 4;
        } else {
            for (Component line : conditionLines) {
                cursorY += TextWrapUtil.lineCount(font, line, TEXT_WIDTH) * LINE_HEIGHT + 2;
            }
            cursorY += 2;
        }

        int effectHeaderY = cursorY;
        cursorY += 12;
        if (recipe.description() != null && !recipe.description().getString().isBlank()) {
            cursorY += TextWrapUtil.lineCount(font, recipe.description(), TEXT_WIDTH) * LINE_HEIGHT + 4;
        } else {
            cursorY += LINE_HEIGHT + 4;
        }

        for (RelicAbilitiesRecipe.RankModifierEntry modifier : recipe.rankModifiers()) {
            Component line = RelicAbilitiesPageRenderer.formatRankModifierLine(modifier);
            cursorY += TextWrapUtil.lineCount(font, line, TEXT_WIDTH) * LINE_HEIGHT + 2;
        }

        return new LayoutMetrics(partnersHeaderY, partnersGridY, conditionsHeaderY, effectHeaderY, cursorY + 6);
    }

    public static void drawScrollableContent(RelicSynergyRecipe recipe, LayoutMetrics metrics, GuiGraphics guiGraphics) {
        Font font = Minecraft.getInstance().font;
        HpslibUiTheme.PanelTheme theme = HpslibUiTheme.current();
        int headerColor = theme.resolveHeaderTextColor(0xFF1F1F1F);
        int bodyColor = theme.resolveSectionTextColor(0xFF3A3A3A);

        guiGraphics.drawString(font, Component.translatable("jei.jei_relics.synergy.partners_header"), PAD_X, metrics.partnersHeaderY(), headerColor, false);
        if (recipe.partners().isEmpty()) {
            guiGraphics.drawString(font, Component.translatable("jei.jei_relics.synergy.no_partners"), PAD_X, metrics.partnersGridY(), bodyColor, false);
        }

        int cursorY = metrics.conditionsHeaderY();
        guiGraphics.drawString(font, Component.translatable("jei.jei_relics.synergy.conditions_header"), PAD_X, cursorY, headerColor, false);
        cursorY += 12;

        List<Component> conditionLines = buildConditionSummaryLines(recipe);
        if (conditionLines.isEmpty()) {
            TextWrapUtil.drawWrapped(
                    guiGraphics,
                    font,
                    Component.translatable("jei.jei_relics.synergy.no_extra_condition"),
                    PAD_X,
                    cursorY,
                    TEXT_WIDTH,
                    LINE_HEIGHT,
                    bodyColor,
                    Integer.MAX_VALUE
            );
        } else {
            for (Component line : conditionLines) {
                int lines = TextWrapUtil.drawWrapped(guiGraphics, font, line, PAD_X, cursorY, TEXT_WIDTH, LINE_HEIGHT, bodyColor, Integer.MAX_VALUE);
                cursorY += lines * LINE_HEIGHT + 2;
            }
        }

        cursorY = metrics.effectHeaderY();
        guiGraphics.drawString(font, Component.translatable("jei.jei_relics.synergy.effect_header"), PAD_X, cursorY, headerColor, false);
        cursorY += 12;

        if (recipe.description() != null && !recipe.description().getString().isBlank()) {
            int lines = TextWrapUtil.drawWrapped(guiGraphics, font, recipe.description(), PAD_X, cursorY, TEXT_WIDTH, LINE_HEIGHT, bodyColor, Integer.MAX_VALUE);
            cursorY += lines * LINE_HEIGHT + 4;
        } else {
            guiGraphics.drawString(font, Component.translatable("jei.jei_relics.synergy.no_description"), PAD_X, cursorY, bodyColor, false);
            cursorY += LINE_HEIGHT + 4;
        }

        for (RelicAbilitiesRecipe.RankModifierEntry modifier : recipe.rankModifiers()) {
            Component line = RelicAbilitiesPageRenderer.formatRankModifierLine(modifier);
            int lines = TextWrapUtil.drawWrapped(guiGraphics, font, line, PAD_X, cursorY, TEXT_WIDTH, LINE_HEIGHT, bodyColor, Integer.MAX_VALUE);
            cursorY += lines * LINE_HEIGHT + 2;
        }
    }

    public static List<Component> buildPartnerTooltipLines(RelicSynergyRecipe.PartnerEntry partner) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("jei.jei_relics.synergy.partner_tooltip_title", partner.displayName()).withStyle(ChatFormatting.GOLD));
        if (!partner.hasExtraRequirements()) {
            lines.add(Component.translatable("jei.jei_relics.synergy.partner_tooltip_equip").withStyle(ChatFormatting.GRAY));
            return lines;
        }
        if (partner.requiredLevel() > 0) {
            lines.add(Component.translatable("jei.jei_relics.synergy.req_level", partner.requiredLevel()).withStyle(ChatFormatting.YELLOW));
        }
        if (partner.requiredRank() > 0) {
            lines.add(Component.translatable("jei.jei_relics.synergy.req_rank", partner.requiredRank()).withStyle(ChatFormatting.YELLOW));
        }
        if (partner.requiredQuality() > 0) {
            lines.add(Component.translatable("jei.jei_relics.synergy.req_quality", partner.requiredQuality()).withStyle(ChatFormatting.AQUA));
        }
        if (partner.requiredProgress() > 0.0D) {
            int percent = (int) Math.round(partner.requiredProgress() * 100.0D);
            lines.add(Component.translatable("jei.jei_relics.synergy.req_progress", percent).withStyle(ChatFormatting.GREEN));
        }
        for (RelicSynergyRecipe.AbilityRequirement req : partner.abilityRequirements()) {
            lines.add(formatAbilityRequirement(req).withStyle(ChatFormatting.DARK_AQUA));
        }
        return lines;
    }

    private static List<Component> buildConditionSummaryLines(RelicSynergyRecipe recipe) {
        List<Component> lines = new ArrayList<>();
        for (RelicSynergyRecipe.PartnerEntry partner : recipe.partners()) {
            if (!partner.hasExtraRequirements()) {
                continue;
            }
            List<Component> reqs = new ArrayList<>();
            if (partner.requiredLevel() > 0) {
                reqs.add(Component.translatable("jei.jei_relics.synergy.req_level", partner.requiredLevel()));
            }
            if (partner.requiredRank() > 0) {
                reqs.add(Component.translatable("jei.jei_relics.synergy.req_rank", partner.requiredRank()));
            }
            if (partner.requiredQuality() > 0) {
                reqs.add(Component.translatable("jei.jei_relics.synergy.req_quality", partner.requiredQuality()));
            }
            if (partner.requiredProgress() > 0.0D) {
                reqs.add(Component.translatable("jei.jei_relics.synergy.req_progress", (int) Math.round(partner.requiredProgress() * 100.0D)));
            }
            for (RelicSynergyRecipe.AbilityRequirement abReq : partner.abilityRequirements()) {
                reqs.add(formatAbilityRequirement(abReq));
            }
            MutableComponent line = Component.literal("• ").withStyle(ChatFormatting.DARK_AQUA)
                    .append(Component.literal(partner.displayName().getString()).withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.BOLD))
                    .append(Component.literal(": ").withStyle(ChatFormatting.DARK_GRAY));
            for (int i = 0; i < reqs.size(); i++) {
                if (i > 0) {
                    line.append(Component.literal(", ").withStyle(ChatFormatting.DARK_GRAY));
                }
                line.append(Component.literal(reqs.get(i).getString()).withStyle(ChatFormatting.DARK_GRAY));
            }
            lines.add(line);
        }
        return lines;
    }

    private static MutableComponent formatAbilityRequirement(RelicSynergyRecipe.AbilityRequirement req) {
        if (req.requiredProgress() > 0.0D && req.requiredQuality() > 0) {
            return Component.translatable(
                    "jei.jei_relics.synergy.req_ability_both",
                    req.abilityName(),
                    (int) Math.round(req.requiredProgress() * 100.0D),
                    req.requiredQuality()
            );
        }
        if (req.requiredProgress() > 0.0D) {
            return Component.translatable(
                    "jei.jei_relics.synergy.req_ability_progress",
                    req.abilityName(),
                    (int) Math.round(req.requiredProgress() * 100.0D)
            );
        }
        if (req.requiredQuality() > 0) {
            return Component.translatable(
                    "jei.jei_relics.synergy.req_ability_quality",
                    req.abilityName(),
                    req.requiredQuality()
            );
        }
        return Component.translatable("jei.jei_relics.synergy.req_ability_unlock", req.abilityName());
    }

    public record LayoutMetrics(
            int partnersHeaderY,
            int partnersGridY,
            int conditionsHeaderY,
            int effectHeaderY,
            int contentHeight
    ) {
    }
}
