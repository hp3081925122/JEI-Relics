# JEI Relics

**JEI Relics** is a client-side JEI and EMI addon for **Relics**, bringing relic abilities, stat scaling ranges, rank modifiers, experience sources, and relic synergies directly into JEI and EMI — with automatic support for Relics ecosystem addons.

## Features

- **Relic Abilities & XP**: Press `R` or `U` on any relic to inspect its max level, max rank, active container slots, every ability's native icon, unlock requirements, inline initial-to-max stat ranges, rank modifiers, and experience sources.
- **Relic Synergies**: Browse relic synergy combinations with clickable relic slots, hoverable activation conditions (required level, rank, quality, progress, and unlocked abilities), and full synergy effect scaling. Pressing `R` or `U` on any relic in a synergy pair immediately surfaces the synergy.
- **Automatic Addon Support**: Dynamically scans all registered `IRelicItem` entries, automatically covering **Relics** as well as Relics ecosystem addons (such as *Reliquified Artifacts*, *More Relics*, *RAM-Compat*, and more) without hardcoding.
- **Native EMI Support & Adaptive Layout**: Includes a native EMI plugin sharing the same data model and adaptive scrollable panels powered by **HPSlib**, keeping pages readable across GUI scales 3 and 4.

## Requirements

- **Relics** (required)
- **JEI (Just Enough Items)** (required)
- **HPSlib** (required)
- **EMI** (optional, native compatibility built in)

## Source Code

- GitHub: https://github.com/hp3081925122/JEI-Relics

---

# JEI Relics

**JEI Relics** 是面向 **Relics（遗物）** 的客户端 JEI / EMI 信息查询附属模组，将遗物的全部能力说明、初始到满级数值区间、阶位强化、经验获取来源以及遗物协同联动直接搬进 JEI 与 EMI，并自动兼容各类 Relics 生态附属模组。

## 核心功能

- **遗物能力与经验**：对任意遗物按 `R` 或 `U`，查看最高等级/阶位、生效位置（饰品栏/主副手/物品栏）、每项能力的原生图标与解锁门槛、内嵌进描述中的初始到满级数值区间、各阶位解锁强化以及全部经验获取来源。
- **遗物协同联动**：展示遗物协同组合与可点击跳转的搭配遗物槽位、悬停即可查看的触发前置条件（等级、阶位、品质、进度与指定能力要求）以及协同效果数值区间；对组合中的任意一件遗物按 `R` 或 `U` 均可直接检索对应协同。
- **自动通吃 Relics 附属**：动态扫描注册表内所有实现 `IRelicItem` 的物品，零硬编码自动支持 **Relics** 本体及各类 Relics 生态附属（如 *Reliquified Artifacts*、*More Relics* 等）。
- **原生 EMI 兼容与自适应排版**：内置原生 EMI 插件，基于 **HPSlib** 共享滚动面板与自适应布局，避免 JEMI 重复桥接，完整兼容 3 倍与 4 倍 GUI 缩放及自定义主题材质包。

## 前置依赖

- **Relics**（必需）
- **JEI（Just Enough Items）**（必需）
- **HPSlib**（必需）
- **EMI**（可选，已内置原生兼容）

## 源码地址

- GitHub：https://github.com/hp3081925122/JEI-Relics
