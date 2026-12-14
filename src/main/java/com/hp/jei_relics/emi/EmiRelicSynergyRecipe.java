package com.hp.jei_relics.emi;

import com.hp.jei_relics.JeiRelics;
import com.hp.jei_relics.data.RelicSynergyRecipe;
import com.hp.jei_relics.render.RelicSynergyPageRenderer;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.hp.hpslib.emi.EmiScrollEntry;
import org.hp.hpslib.layout.EmiLayout;

import java.util.ArrayList;
import java.util.List;

// 遗物协同联动的原生 EMI 信息页，与 JEI 共享布局与数据模型。
public final class EmiRelicSynergyRecipe implements EmiRecipe {
    private final RelicSynergyRecipe recipe;
    private final EmiStack ownerStack;
    private final List<EmiIngredient> inputs;
    private final List<EmiStack> outputs;

    public EmiRelicSynergyRecipe(RelicSynergyRecipe recipe) {
        this.recipe = recipe;
        this.ownerStack = EmiStack.of(recipe.ownerStack());
        List<EmiStack> related = new ArrayList<>(recipe.allRelatedStacks().size());
        for (ItemStack stack : recipe.allRelatedStacks()) {
            if (!stack.isEmpty()) {
                related.add(EmiStack.of(stack));
            }
        }
        this.inputs = List.copyOf(related);
        this.outputs = List.copyOf(related);
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return EmiRelicsPlugin.SYNERGIES;
    }

    @Override
    public ResourceLocation getId() {
        return JeiRelics.id("/synergies/" + recipe.ownerRelicId().getNamespace() + "/" + recipe.ownerRelicId().getPath() + "/" + recipe.synergyId());
    }

    @Override
    public List<EmiIngredient> getInputs() {
        return inputs;
    }

    @Override
    public List<EmiStack> getOutputs() {
        return outputs;
    }

    @Override
    public boolean supportsRecipeTree() {
        return false;
    }

    @Override
    public int getDisplayWidth() {
        return RelicSynergyPageRenderer.WIDTH;
    }

    @Override
    public int getDisplayHeight() {
        return EmiLayout.fitHeight(RelicSynergyPageRenderer.PREFERRED_HEIGHT, RelicSynergyPageRenderer.MIN_HEIGHT);
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        widgets.addDrawable(
                0,
                0,
                RelicSynergyPageRenderer.WIDTH,
                RelicSynergyPageRenderer.HEADER_Y + RelicSynergyPageRenderer.HEADER_HEIGHT,
                (guiGraphics, mouseX, mouseY, delta) -> RelicSynergyPageRenderer.drawHeader(recipe, guiGraphics)
        );

        widgets.addSlot(ownerStack, RelicSynergyPageRenderer.HEADER_SLOT_X, RelicSynergyPageRenderer.HEADER_SLOT_Y)
                .drawBack(true)
                .recipeContext(this);

        RelicSynergyPageRenderer.LayoutMetrics metrics = RelicSynergyPageRenderer.measureLayout(recipe);
        List<EmiScrollEntry> entries = new ArrayList<>(recipe.partners().size());
        for (int index = 0; index < recipe.partners().size(); index++) {
            RelicSynergyRecipe.PartnerEntry partner = recipe.partners().get(index);
            int col = index % RelicSynergyPageRenderer.PARTNER_GRID_COLUMNS;
            int row = index / RelicSynergyPageRenderer.PARTNER_GRID_COLUMNS;
            int slotX = RelicSynergyPageRenderer.PARTNER_GRID_LEFT + col * 18;
            int slotY = metrics.partnersGridY() + row * 18;
            entries.add(EmiScrollEntry.slot(
                    slotX,
                    slotY,
                    EmiStack.of(partner.stack()),
                    RelicSynergyPageRenderer.buildPartnerTooltipLines(partner)
            ));
        }

        int viewportHeight = Math.max(40, widgets.getHeight() - RelicSynergyPageRenderer.CONTENT_Y - RelicSynergyPageRenderer.CONTENT_BOTTOM_MARGIN);
        widgets.add(new EmiCustomScrollWidget(
                this,
                entries,
                RelicSynergyPageRenderer.CONTENT_X,
                RelicSynergyPageRenderer.CONTENT_Y,
                RelicSynergyPageRenderer.CONTENT_WIDTH,
                viewportHeight,
                metrics.contentHeight(),
                guiGraphics -> RelicSynergyPageRenderer.drawScrollableContent(recipe, metrics, guiGraphics)
        ));
    }
}
