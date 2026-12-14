package com.hp.jei_relics.data;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

// 遗物协同联动信息页数据模型，供 JEI 与 EMI 共用。
public record RelicSynergyRecipe(
        ResourceLocation recipeId,
        ResourceLocation ownerRelicId,
        String synergyId,
        ItemStack ownerStack,
        Component ownerName,
        Component synergyName,
        @Nullable ResourceLocation iconTexture,
        @Nullable Component description,
        List<RelicAbilitiesRecipe.RankModifierEntry> rankModifiers,
        List<PartnerEntry> partners,
        List<ItemStack> allRelatedStacks
) {
    // 以 recipeId 作为唯一键，避免 ItemStack 引用比较导致 JEI 在缓存重建后出现重复协同配方。
    @Override
    public boolean equals(Object obj) {
        return this == obj || (obj instanceof RelicSynergyRecipe other && recipeId.equals(other.recipeId));
    }

    @Override
    public int hashCode() {
        return recipeId.hashCode();
    }

    // 协同所需的单个遗物条件，用于渲染真实可点击槽位与悬停条件说明。
    public record PartnerEntry(
            ResourceLocation relicId,
            ItemStack stack,
            Component displayName,
            int requiredLevel,
            int requiredRank,
            int requiredQuality,
            double requiredProgress,
            List<AbilityRequirement> abilityRequirements
    ) {
        public boolean hasExtraRequirements() {
            return requiredLevel > 0
                    || requiredRank > 0
                    || requiredQuality > 0
                    || requiredProgress > 0.0D
                    || !abilityRequirements.isEmpty();
        }
    }

    // 搭配遗物上某项具体能力的进度或品质前置要求。
    public record AbilityRequirement(
            Component abilityName,
            double requiredProgress,
            int requiredQuality
    ) {
    }
}
