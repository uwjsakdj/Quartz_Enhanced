package com.uwjsakdj.quartz_enhanced.init.potion;

import com.uwjsakdj.quartz_enhanced.Quartz_Enhanced;
import com.uwjsakdj.quartz_enhanced.effect.ModEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModPotions {
    public static final DeferredRegister<Potion> POTIONS =
            DeferredRegister.create(ForgeRegistries.POTIONS, Quartz_Enhanced.MOD_ID);

    // 基础版：3分钟，等级 I
    public static final RegistryObject<Potion> PRICKLY_POTION = POTIONS.register("prickly",
            () -> new Potion(new MobEffectInstance(ModEffects.PRICKLY.get(), 3600, 0)));

    // 延长版：8分钟，等级 I
    public static final RegistryObject<Potion> LONG_PRICKLY_POTION = POTIONS.register("long_prickly",
            () -> new Potion(new MobEffectInstance(ModEffects.PRICKLY.get(), 9600, 0)));

    // 强化版：1分30秒，等级 II
    public static final RegistryObject<Potion> STRONG_PRICKLY_POTION = POTIONS.register("strong_prickly",
            () -> new Potion(new MobEffectInstance(ModEffects.PRICKLY.get(), 1800, 1)));

    // --- 穿叶药水 ---
    // 基础版：3分钟，等级 I
    public static final RegistryObject<Potion> LEAF_PHASING_POTION = POTIONS.register("leaf_phasing",
            () -> new Potion(new MobEffectInstance(ModEffects.LEAF_PHASING.get(), 3600, 0)));

    // 延长版：8分钟，等级 I
    public static final RegistryObject<Potion> LONG_LEAF_PHASING_POTION = POTIONS.register("long_leaf_phasing",
            () -> new Potion(new MobEffectInstance(ModEffects.LEAF_PHASING.get(), 9600, 0)));

    public static void register(IEventBus eventBus) {
        POTIONS.register(eventBus);
    }
}