package com.uwjsakdj.quartz_enhanced.mixin;

import com.uwjsakdj.quartz_enhanced.init.tool.BlazeQuartzKnife;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Field;

@Pseudo
@Mixin(targets = "vectorwing.farmersdelight.common.block.entity.CuttingBoardBlockEntity")
public abstract class CuttingBoardMixin {

    @Inject(method = "processStoredItemUsingTool", at = @At("HEAD"), cancellable = true)
    @SuppressWarnings("ConstantConditions")
    private void quartz_enhanced$onProcessHead(ItemStack toolStack, @Nullable Player player,
                                               CallbackInfoReturnable<Boolean> cir) {
        if (!(toolStack.getItem() instanceof BlazeQuartzKnife)) return;
        if (player == null) return;

        // 反射找到存储物品的 ItemStack 字段
        Field storedField = quartz_enhanced$findStoredField();
        if (storedField == null) return;

        try {
            storedField.setAccessible(true);
            ItemStack stored = (ItemStack) storedField.get(this);
            if (stored == null || stored.isEmpty()) return;

            ItemStack output = quartz_enhanced$getCookedOutput(stored);
            if (output.isEmpty()) return;

            // 消耗 1 个物品
            stored.shrink(1);
            if (stored.isEmpty()) {
                storedField.set(this, ItemStack.EMPTY);
            }

            // 取消原版逻辑
            cir.setReturnValue(true);

            Level level = player.level();
            BlockPos pos = ((BlockEntity) (Object) this).getBlockPos();

            // 弹出主产物（熟肉丁 ×2）
            Block.popResource(level, pos, output);

            // 25% 概率弹出骨粉副产物
            if (level.random.nextFloat() < 0.25F) {
                Block.popResource(level, pos, new ItemStack(Items.BONE_MEAL));
            }

            // 播放切割音效
            level.playSound(null, pos, SoundEvents.WOOD_HIT, player.getSoundSource(), 1.0F, 1.0F);

            // 消耗 1 点耐久
            toolStack.hurtAndBreak(1, player, (p) -> p.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        } catch (Exception ignored) {
        }
    }

    @Unique
    private Field quartz_enhanced$findStoredField() {
        // 优先找名字包含 "stored" 或 "item" 的 ItemStack 字段
        Field fallback = null;
        for (Field field : this.getClass().getDeclaredFields()) {
            if (field.getType() == ItemStack.class) {
                String name = field.getName().toLowerCase();
                if (name.contains("stored") || name.contains("item")) {
                    return field;
                }
                if (fallback == null) {
                    fallback = field;
                }
            }
        }
        return fallback;
    }

    @Unique
    private static ItemStack quartz_enhanced$getCookedOutput(ItemStack stored) {
        if (stored.is(Items.CHICKEN)) return quartz_enhanced$fdItem("cooked_chicken_cuts", 2);
        if (stored.is(Items.BEEF)) return quartz_enhanced$fdItem("beef_patty", 2);
        if (stored.is(Items.PORKCHOP)) return quartz_enhanced$fdItem("cooked_bacon", 2);
        if (stored.is(Items.MUTTON)) return quartz_enhanced$fdItem("cooked_mutton_chops", 2);
        if (stored.is(Items.COD)) return quartz_enhanced$fdItem("cooked_cod_slice", 2);
        if (stored.is(Items.SALMON)) return quartz_enhanced$fdItem("cooked_salmon_slice", 2);
        return ItemStack.EMPTY;
    }

    @Unique
    private static ItemStack quartz_enhanced$fdItem(String id, int count) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("farmersdelight", id));
        if (item == null) return ItemStack.EMPTY;
        return new ItemStack(item, count);
    }
}