package com.hp.jei_relics.emi;

import com.hp.jei_relics.JeiRelics;
import com.hp.jei_relics.data.RelicAbilitiesRecipe;
import com.hp.jei_relics.data.RelicSynergyRecipe;
import com.hp.jei_relics.data.RelicsDataCache;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiStack;

// 注册 JEI Relics 的原生 EMI 分类与信息页，复用与 JEI 一致的分类 ID 以避免 JEMI 重复桥接。
@EmiEntrypoint
public final class EmiRelicsPlugin implements EmiPlugin {
    public static final EmiRecipeCategory ABILITIES = new EmiRecipeCategory(
            JeiRelics.id("abilities"),
            EmiStack.of(RelicsDataCache.getAbilitiesCategoryIcon())
    );
    public static final EmiRecipeCategory SYNERGIES = new EmiRecipeCategory(
            JeiRelics.id("synergies"),
            EmiStack.of(RelicsDataCache.getSynergiesCategoryIcon())
    );

    @Override
    public void register(EmiRegistry registry) {
        registry.addCategory(ABILITIES);
        registry.addCategory(SYNERGIES);

        RelicsDataCache.Snapshot snapshot = RelicsDataCache.rebuild();
        for (RelicAbilitiesRecipe ability : snapshot.abilities()) {
            registry.addRecipe(new EmiRelicAbilitiesRecipe(ability));
        }
        for (RelicSynergyRecipe synergy : snapshot.synergies()) {
            registry.addRecipe(new EmiRelicSynergyRecipe(synergy));
        }
    }
}
