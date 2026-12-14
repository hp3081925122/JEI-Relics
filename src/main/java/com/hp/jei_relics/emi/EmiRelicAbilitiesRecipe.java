package com.hp.jei_relics.emi;

import com.hp.jei_relics.JeiRelics;
import com.hp.jei_relics.data.RelicAbilitiesRecipe;
import com.hp.jei_relics.render.RelicAbilitiesPageRenderer;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.hp.hpslib.layout.EmiLayout;

import java.util.List;

// 1.20.1 遗物能力与经验来源的原生 EMI 信息页，与 JEI 共享布局与数据模型。
public final class EmiRelicAbilitiesRecipe implements EmiRecipe {
    private final RelicAbilitiesRecipe recipe;
    private final EmiStack relicStack;

    public EmiRelicAbilitiesRecipe(RelicAbilitiesRecipe recipe) {
        this.recipe = recipe;
        this.relicStack = EmiStack.of(recipe.relicStack());
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return EmiRelicsPlugin.ABILITIES;
    }

    @Override
    public ResourceLocation getId() {
        return JeiRelics.id("/abilities/" + recipe.relicId().getNamespace() + "/" + recipe.relicId().getPath());
    }

    @Override
    public List<EmiIngredient> getInputs() {
        return List.of(relicStack);
    }

    @Override
    public List<EmiStack> getOutputs() {
        return List.of(relicStack);
    }

    @Override
    public boolean supportsRecipeTree() {
        return false;
    }

    @Override
    public int getDisplayWidth() {
        return RelicAbilitiesPageRenderer.WIDTH;
    }

    @Override
    public int getDisplayHeight() {
        return EmiLayout.fitHeight(RelicAbilitiesPageRenderer.PREFERRED_HEIGHT, RelicAbilitiesPageRenderer.MIN_HEIGHT);
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        widgets.addDrawable(
                0,
                0,
                RelicAbilitiesPageRenderer.WIDTH,
                RelicAbilitiesPageRenderer.HEADER_Y + RelicAbilitiesPageRenderer.HEADER_HEIGHT,
                (guiGraphics, mouseX, mouseY, delta) -> RelicAbilitiesPageRenderer.drawHeader(recipe, guiGraphics)
        );

        var headerSlot = widgets.addSlot(relicStack, RelicAbilitiesPageRenderer.HEADER_SLOT_X, RelicAbilitiesPageRenderer.HEADER_SLOT_Y)
                .drawBack(true)
                .recipeContext(this);
        for (Component line : RelicAbilitiesPageRenderer.buildHeaderTooltipLines(recipe)) {
            headerSlot.appendTooltip(line);
        }

        RelicAbilitiesPageRenderer.LayoutMetrics metrics = RelicAbilitiesPageRenderer.measureLayout(recipe);
        int viewportHeight = Math.max(40, widgets.getHeight() - RelicAbilitiesPageRenderer.CONTENT_Y - RelicAbilitiesPageRenderer.CONTENT_BOTTOM_MARGIN);
        widgets.add(new EmiCustomScrollWidget(
                this,
                List.of(),
                RelicAbilitiesPageRenderer.CONTENT_X,
                RelicAbilitiesPageRenderer.CONTENT_Y,
                RelicAbilitiesPageRenderer.CONTENT_WIDTH,
                viewportHeight,
                metrics.contentHeight(),
                guiGraphics -> RelicAbilitiesPageRenderer.drawScrollableContent(recipe, metrics, guiGraphics)
        ));
    }
}
