package com.uwjsakdj.quartz_enhanced.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class BlazeQuartzArmorItem extends ModArmorItem {

    public BlazeQuartzArmorItem(ArmorItem.Type type) {
        super(ModArmorMaterials.BLAZE_QUARTZ, type,
                new Properties().fireResistant());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        // 金色烈焰庇护提示（放在最上面）
        tooltip.add(Component.translatable("tooltip.quartz_enhanced.blaze_quartz_armor.protection")
                .withStyle(ChatFormatting.GOLD));
        // 调用父类，会再追加灰色材质描述
        super.appendHoverText(stack, level, tooltip, flag);
    }
}