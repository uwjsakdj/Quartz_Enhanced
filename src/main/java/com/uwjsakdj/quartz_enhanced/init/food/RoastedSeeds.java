package com.uwjsakdj.quartz_enhanced.init.food;

import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;

public class RoastedSeeds extends Item {

    public static final FoodProperties ROASTED_SEEDS_FOOD = new FoodProperties.Builder()
            .nutrition(1)              // 饱食度 1
            .saturationMod(0.1F)       // 饱和度系数
            .build();

    public RoastedSeeds() {
        super(new Item.Properties().food(ROASTED_SEEDS_FOOD));
    }
}