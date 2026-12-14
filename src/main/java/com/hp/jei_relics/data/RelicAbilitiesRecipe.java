package com.hp.jei_relics.data;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

// 遗物能力与经验来源信息页数据模型，供 JEI 与 EMI 共用。
public record RelicAbilitiesRecipe(
        ResourceLocation relicId,
        ItemStack relicStack,
        Component displayName,
        @Nullable Component overview,
        int maxLevel,
        int maxRank,
        int initialExpCost,
        Component activeContainers,
        int synergyCount,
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

    // 单项能力的展示快照，包含图标、门槛、成长描述、阶位强化与经验获取方式。
    public record AbilityEntry(
            String abilityId,
            Component name,
            @Nullable ResourceLocation iconTexture,
            int requiredLevel,
            int requiredRank,
            int maxLevel,
            boolean activeAbility,
            boolean requiresResearch,
            @Nullable Component description,
            List<RankModifierEntry> rankModifiers,
            List<ExperienceSourceEntry> experienceSources
    ) {
    }

    // 阶位解锁强化条目。
    public record RankModifierEntry(
            int requiredRank,
            Component description
    ) {
    }

    // 能力经验获取来源条目。
    public record ExperienceSourceEntry(
            Component description,
            @Nullable Component condition
    ) {
    }
}
