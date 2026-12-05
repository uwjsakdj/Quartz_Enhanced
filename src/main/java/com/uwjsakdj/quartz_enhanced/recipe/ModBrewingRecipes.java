package com.uwjsakdj.quartz_enhanced.recipe;

import com.uwjsakdj.quartz_enhanced.Quartz_Enhanced;
import com.uwjsakdj.quartz_enhanced.init.potion.ModPotions;
import com.uwjsakdj.quartz_enhanced.item.ModItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.brewing.BrewingRecipe;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import net.minecraftforge.common.crafting.StrictNBTIngredient;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

@Mod.EventBusSubscriber(modid = Quartz_Enhanced.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ModBrewingRecipes {

    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            // 1. 基础版：粗制的药水 + 石英碎刺 = 皮刺药水
            ItemStack awkwardPotion = PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.AWKWARD);
            ItemStack pricklyPotion = PotionUtils.setPotion(new ItemStack(Items.POTION), ModPotions.PRICKLY_POTION.get());
            ItemStack longPricklyPotion = PotionUtils.setPotion(new ItemStack(Items.POTION), ModPotions.LONG_PRICKLY_POTION.get());
            ItemStack strongPricklyPotion = PotionUtils.setPotion(new ItemStack(Items.POTION), ModPotions.STRONG_PRICKLY_POTION.get());

            // 使用 StrictNBTIngredient 来精确匹配药水的 NBT 数据
            BrewingRecipeRegistry.addRecipe(new BrewingRecipe(
                    StrictNBTIngredient.of(awkwardPotion),
                    Ingredient.of(ModItems.QUARTZ_SPLINTER.get()),
                    pricklyPotion
            ));

            // 2. 延长版：皮刺药水 + 红石 = 延长版皮刺药水
            BrewingRecipeRegistry.addRecipe(new BrewingRecipe(
                    StrictNBTIngredient.of(pricklyPotion),
                    Ingredient.of(Items.REDSTONE),
                    longPricklyPotion
            ));

            // 3. 强化版：皮刺药水 + 萤石粉 = 强化版皮刺药水
            BrewingRecipeRegistry.addRecipe(new BrewingRecipe(
                    StrictNBTIngredient.of(pricklyPotion),
                    Ingredient.of(Items.GLOWSTONE_DUST),
                    strongPricklyPotion
            ));

            // ================= 穿叶药水 =================
            ItemStack leafPhasingPotion = PotionUtils.setPotion(new ItemStack(Items.POTION), ModPotions.LEAF_PHASING_POTION.get());
            ItemStack longLeafPhasingPotion = PotionUtils.setPotion(new ItemStack(Items.POTION), ModPotions.LONG_LEAF_PHASING_POTION.get());

            // 1. 基础版：粗制的药水 + 自然共鸣石 = 穿叶药水
            BrewingRecipeRegistry.addRecipe(new BrewingRecipe(
                    StrictNBTIngredient.of(awkwardPotion),
                    Ingredient.of(ModItems.NATURE_RESONANCE_STONE.get()),
                    leafPhasingPotion
            ));

            // 2. 延长版：穿叶药水 + 红石 = 延长版穿叶药水
            BrewingRecipeRegistry.addRecipe(new BrewingRecipe(
                    StrictNBTIngredient.of(leafPhasingPotion),
                    Ingredient.of(Items.REDSTONE),
                    longLeafPhasingPotion
            ));

        });
    }
}