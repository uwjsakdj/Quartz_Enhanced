package com.uwjsakdj.quartz_enhanced.recipe;

import com.uwjsakdj.quartz_enhanced.Quartz_Enhanced;
import com.uwjsakdj.quartz_enhanced.init.ModPotions;
import com.uwjsakdj.quartz_enhanced.item.ModItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.brewing.BrewingRecipe;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

@Mod.EventBusSubscriber(modid = Quartz_Enhanced.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ModBrewingRecipes {

    public static void onCommonSetup(FMLCommonSetupEvent event) {
        // BrewingRecipeRegistry 不是线程安全的，必须在 enqueueWork 中执行
        event.enqueueWork(() -> {
            // 1. 基础版：粗制的药水 + 石英碎刺 = 皮刺药水
            ItemStack awkwardPotion = PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.AWKWARD);
            ItemStack pricklyPotion = PotionUtils.setPotion(new ItemStack(Items.POTION), ModPotions.PRICKLY_POTION.get());

            BrewingRecipeRegistry.addRecipe(new BrewingRecipe(
                    Ingredient.of(awkwardPotion),
                    Ingredient.of(ModItems.QUARTZ_SPLINTER.get()),
                    pricklyPotion
            ));

            // 2. 延长版：皮刺药水 + 红石 = 延长版皮刺药水
            ItemStack longPricklyPotion = PotionUtils.setPotion(new ItemStack(Items.POTION), ModPotions.LONG_PRICKLY_POTION.get());

            BrewingRecipeRegistry.addRecipe(new BrewingRecipe(
                    Ingredient.of(pricklyPotion),
                    Ingredient.of(Items.REDSTONE),
                    longPricklyPotion
            ));

            // 3. 强化版：皮刺药水 + 萤石粉 = 强化版皮刺药水
            ItemStack strongPricklyPotion = PotionUtils.setPotion(new ItemStack(Items.POTION), ModPotions.STRONG_PRICKLY_POTION.get());

            BrewingRecipeRegistry.addRecipe(new BrewingRecipe(
                    Ingredient.of(pricklyPotion),
                    Ingredient.of(Items.GLOWSTONE_DUST),
                    strongPricklyPotion
            ));
        });
    }
}