package com.hp.jei_relics.data;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

// 1.20.1 遗物能力与经验来源信息页数据模型，供 JEI 与 EMI 共用。
public record RelicAbilitiesRecipe(
        ResourceLocation relicId,
        ItemStack relicStack,
        Component displayName,
        @Nullable Component experienceGuide,
        int maxLevel,
        int initialExpCost,
        int expStep,
        List<AbilityEntry> abilities
) {
    // 以 relicId 作为唯一键，避免 ItemStack 引用比较导致 JEI 在缓存重建后出现重复配方。
    @Override
    public boolean equals(Object obj) {
        return this == obj || (obj instanceof RelicAbilitiesRecipe other && relicId.equals(other.relicId));
    }

    @Override
    public int hashCode() {
        return relicId.hashCode();
    }

    // 单项能力的展示快照。
    public record AbilityEntry(
            String abilityId,
            Component name,
            @Nullable ResourceLocation iconTexture,
            int requiredLevel,
            int requiredPoints,
            int maxLevel,
            boolean activeAbility,
            @Nullable Component description,
            List<StatLine> stats
    ) {
    }

    // 能力词条标题与初始到满级数值区间。
    public record StatLine(
            Component title,
            Component value
    ) {
    }
}
