package com.uwjsakdj.quartz_enhanced.init.food;

import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import org.jetbrains.annotations.NotNull;

public class RoastedSeeds extends Item {

    public static final FoodProperties ROASTED_SEEDS_FOOD = new FoodProperties.Builder()
            .nutrition(1)
            .saturationMod(0.1F)
            .build();

    public RoastedSeeds() {
        super(new Item.Properties().food(ROASTED_SEEDS_FOOD));
    }

    // 极快食用：8 ticks（0.4秒）
    @Override
    public int getUseDuration(@NotNull ItemStack stack) {
        return 8;
    }

    // 显示吃食物的动画
    @Override
    public @NotNull UseAnim getUseAnimation(@NotNull ItemStack stack) {
        return UseAnim.EAT;
    }
}