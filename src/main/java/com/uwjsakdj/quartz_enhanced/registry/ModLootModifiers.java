package com.uwjsakdj.quartz_enhanced.registry;

import com.mojang.serialization.Codec;
import com.uwjsakdj.quartz_enhanced.Quartz_Enhanced;
import com.uwjsakdj.quartz_enhanced.loot.BlazeQuartzPickaxeLootModifier;
import com.uwjsakdj.quartz_enhanced.loot.CharcoalAxeLootModifier;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModLootModifiers {

    public static final DeferredRegister<Codec<? extends IGlobalLootModifier>> LOOT_MODIFIER_SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, Quartz_Enhanced.MOD_ID);


    public static final RegistryObject<Codec<CharcoalAxeLootModifier>> CHARCOAL_AXE =
            LOOT_MODIFIER_SERIALIZERS.register("charcoal_axe", () -> CharcoalAxeLootModifier.CODEC);
    public static final RegistryObject<Codec<BlazeQuartzPickaxeLootModifier>> BLAZE_QUARTZ_PICKAXE =
            LOOT_MODIFIER_SERIALIZERS.register("blaze_quartz_pickaxe", () -> BlazeQuartzPickaxeLootModifier.CODEC);
}