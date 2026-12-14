package com.hp.jei_relics.jei;

import com.hp.jei_relics.JeiRelics;
import com.hp.jei_relics.data.RelicSynergyRecipe;
import com.hp.jei_relics.render.RelicSynergyPageRenderer;
import com.mojang.blaze3d.systems.RenderSystem;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.hp.hpslib.jei.compat.AbstractJeiCategory;
import org.hp.hpslib.jei.compat.JeiRecipeKey;
import org.hp.hpslib.jei.compat.JeiSlotCompat;
import org.hp.hpslib.jei.widget.ScrollableSlotPanelWidget;
import org.hp.hpslib.jei.widget.SlotPlacement;
import org.hp.hpslib.layout.JeiLayout;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

// JEI 分类：展示遗物协同联动组合、触发前置条件与协同效果，支持通过槽位在关联遗物间直接跳转。
public final class RelicSynergyCategory extends AbstractJeiCategory<RelicSynergyRecipe> {
    public static final JeiRecipeKey<RelicSynergyRecipe> RECIPE_KEY =
            JeiRecipeKey.create(JeiRelics.MOD_ID, "synergies", RelicSynergyRecipe.class);

    private static final String HEADER_SLOT_NAME = "synergy_owner";

    public RelicSynergyCategory(IGuiHelper guiHelper, ItemStack iconStack) {
        super(
                RECIPE_KEY,
                Component.translatable("jei.jei_relics.category.synergies"),
                guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK, iconStack)
        );
    }

    @Override
    public int getWidth() {
        return RelicSynergyPageRenderer.WIDTH;
    }

    @Override
    public int getHeight() {
        return JeiLayout.fitHeight(RelicSynergyPageRenderer.PREFERRED_HEIGHT, RelicSynergyPageRenderer.MIN_HEIGHT);
    }

    @Override
    protected ResourceLocation getRecipeId(RelicSynergyRecipe recipe) {
        return recipe.recipeId();
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RelicSynergyRecipe recipe, IFocusGroup focuses) {
        JeiSlotCompat.addItem(
                builder.addSlot(RecipeIngredientRole.OUTPUT, RelicSynergyPageRenderer.HEADER_SLOT_X + 1, RelicSynergyPageRenderer.HEADER_SLOT_Y + 1)
                        .setStandardSlotBackground()
                        .setSlotName(HEADER_SLOT_NAME),
                recipe.ownerStack()
        );

        for (RelicSynergyRecipe.PartnerEntry partner : recipe.partners()) {
            JeiSlotCompat.addItem(
                    builder.addSlot(RecipeIngredientRole.INPUT, RelicSynergyPageRenderer.CONTENT_X + RelicSynergyPageRenderer.PARTNER_GRID_LEFT + 1, RelicSynergyPageRenderer.CONTENT_Y + 18)
                            .setStandardSlotBackground(),
                    partner.stack()
            ).addRichTooltipCallback((slot, tooltip) -> {
                for (Component line : RelicSynergyPageRenderer.buildPartnerTooltipLines(partner)) {
                    tooltip.add(line);
                }
            });
        }

        // 将主遗物与所有协同搭配遗物均注册为隐形输入/输出，任意一件按 R 或 U 均可检索本协同页。
        JeiSlotCompat.addInvisibleItems(builder, RecipeIngredientRole.INPUT, recipe.allRelatedStacks());
        JeiSlotCompat.addInvisibleItems(builder, RecipeIngredientRole.OUTPUT, recipe.allRelatedStacks());
    }

    @Override
    public void draw(RelicSynergyRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        RelicSynergyPageRenderer.drawHeader(recipe, guiGraphics);
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, RelicSynergyRecipe recipe, IFocusGroup focuses) {
        RelicSynergyPageRenderer.LayoutMetrics metrics = RelicSynergyPageRenderer.measureLayout(recipe);
        List<IRecipeSlotDrawable> partnerSlots = JeiSlotCompat.collectSlotsExcludingNames(builder, Set.of(HEADER_SLOT_NAME));
        List<SlotPlacement> placements = new ArrayList<>(partnerSlots.size());
        for (int index = 0; index < partnerSlots.size(); index++) {
            int col = index % RelicSynergyPageRenderer.PARTNER_GRID_COLUMNS;
            int row = index / RelicSynergyPageRenderer.PARTNER_GRID_COLUMNS;
            int slotX = RelicSynergyPageRenderer.PARTNER_GRID_LEFT + col * 18 + 1;
            int slotY = metrics.partnersGridY() + row * 18 + 1;
            placements.add(new SlotPlacement(slotX, slotY));
        }

        int viewportHeight = getHeight() - RelicSynergyPageRenderer.CONTENT_Y - RelicSynergyPageRenderer.CONTENT_BOTTOM_MARGIN;
        ScrollableSlotPanelWidget.builder(
                        RelicSynergyPageRenderer.CONTENT_X,
                        RelicSynergyPageRenderer.CONTENT_Y,
                        RelicSynergyPageRenderer.CONTENT_WIDTH,
                        viewportHeight
                )
                .contentHeight(metrics.contentHeight())
                .slots(partnerSlots, placements)
                .contentDrawer((guiGraphics, visibleTop, visibleBottom) -> {
                    RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                    RelicSynergyPageRenderer.drawScrollableContent(recipe, metrics, guiGraphics);
                    RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                })
                .build()
                .register(builder, partnerSlots);
    }
}
