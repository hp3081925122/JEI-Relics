package com.hp.jei_relics.jei;

import com.hp.jei_relics.JeiRelics;
import com.hp.jei_relics.data.RelicAbilitiesRecipe;
import com.hp.jei_relics.render.RelicAbilitiesPageRenderer;
import com.mojang.blaze3d.systems.RenderSystem;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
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
import org.hp.hpslib.layout.JeiLayout;

import java.util.List;

// JEI 分类：展示遗物的全部能力描述、初始到满级数值区间、阶位强化与经验获取来源。
public final class RelicAbilitiesCategory extends AbstractJeiCategory<RelicAbilitiesRecipe> {
    public static final JeiRecipeKey<RelicAbilitiesRecipe> RECIPE_KEY =
            JeiRecipeKey.create(JeiRelics.MOD_ID, "abilities", RelicAbilitiesRecipe.class);

    public RelicAbilitiesCategory(IGuiHelper guiHelper, ItemStack iconStack) {
        super(
                RECIPE_KEY,
                Component.translatable("jei.jei_relics.category.abilities"),
                guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK, iconStack)
        );
    }

    @Override
    public int getWidth() {
        return RelicAbilitiesPageRenderer.WIDTH;
    }

    @Override
    public int getHeight() {
        return JeiLayout.fitHeight(RelicAbilitiesPageRenderer.PREFERRED_HEIGHT, RelicAbilitiesPageRenderer.MIN_HEIGHT);
    }

    @Override
    protected ResourceLocation getRecipeId(RelicAbilitiesRecipe recipe) {
        return JeiRelics.id("abilities/" + recipe.relicId().getNamespace() + "/" + recipe.relicId().getPath());
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RelicAbilitiesRecipe recipe, IFocusGroup focuses) {
        JeiSlotCompat.addItem(
                builder.addSlot(RecipeIngredientRole.INPUT, RelicAbilitiesPageRenderer.HEADER_SLOT_X + 1, RelicAbilitiesPageRenderer.HEADER_SLOT_Y + 1)
                        .setStandardSlotBackground(),
                recipe.relicStack()
        ).addRichTooltipCallback((slot, tooltip) -> {
            for (Component line : RelicAbilitiesPageRenderer.buildHeaderTooltipLines(recipe)) {
                tooltip.add(line);
            }
        });

        // 同时注册隐形输出，确保对遗物按 R 或 U 均可打开能力与经验来源页。
        JeiSlotCompat.addInvisibleItems(builder, RecipeIngredientRole.OUTPUT, List.of(recipe.relicStack()));
    }

    @Override
    public void draw(RelicAbilitiesRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        RelicAbilitiesPageRenderer.drawHeader(recipe, guiGraphics);
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, RelicAbilitiesRecipe recipe, IFocusGroup focuses) {
        RelicAbilitiesPageRenderer.LayoutMetrics metrics = RelicAbilitiesPageRenderer.measureLayout(recipe);
        int viewportHeight = getHeight() - RelicAbilitiesPageRenderer.CONTENT_Y - RelicAbilitiesPageRenderer.CONTENT_BOTTOM_MARGIN;

        ScrollableSlotPanelWidget.builder(
                        RelicAbilitiesPageRenderer.CONTENT_X,
                        RelicAbilitiesPageRenderer.CONTENT_Y,
                        RelicAbilitiesPageRenderer.CONTENT_WIDTH,
                        viewportHeight
                )
                .contentHeight(metrics.contentHeight())
                .contentDrawer((guiGraphics, visibleTop, visibleBottom) -> {
                    RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                    RelicAbilitiesPageRenderer.drawScrollableContent(recipe, metrics, guiGraphics);
                    RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                })
                .build()
                .register(builder);
    }
}
