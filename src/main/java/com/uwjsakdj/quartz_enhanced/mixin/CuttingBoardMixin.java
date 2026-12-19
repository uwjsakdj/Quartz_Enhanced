package com.uwjsakdj.quartz_enhanced.mixin;

import com.uwjsakdj.quartz_enhanced.init.tool.BlazeQuartzKnife;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "vectorwing.farmersdelight.common.block.entity.CuttingBoardBlockEntity")
public abstract class CuttingBoardMixin {

    @Shadow
    public ItemStack getStoredItem() { return ItemStack.EMPTY; }

    @Shadow
    public void setStoredItem(ItemStack stack) { }

    // Shadow BlockEntity.getBlockPos()，绕开 (BlockEntity) this 的强转问题
    @Shadow
    public abstract BlockPos getBlockPos();

    @Unique
    private static final TagKey<Item> FORGE_RAW_MEAT =
            TagKey.create(Registries.ITEM, new ResourceLocation("forge", "foods/raw_meat"));

    @Unique
    private static final TagKey<Item> FORGE_RAW_FISH =
            TagKey.create(Registries.ITEM, new ResourceLocation("forge", "foods/raw_fish"));

    @Inject(method = "processStoredItemUsingTool", at = @At("HEAD"), cancellable = true)
    private void quartz_enhanced$onProcessHead(ItemStack toolStack, @Nullable Player player,
                                               CallbackInfoReturnable<Boolean> cir) {
        if (!(toolStack.getItem() instanceof BlazeQuartzKnife)) return;
        if (player == null) return;

        ItemStack stored = getStoredItem();
        if (stored.isEmpty()) return;

        Level level = player.level();
        ItemStack cooked = quartz_enhanced$getCookedVersion(stored, level);
        if (cooked == null) return;

        cir.setReturnValue(true);

        ItemStack remaining = stored.copy();
        remaining.shrink(1);
        setStoredItem(remaining.isEmpty() ? ItemStack.EMPTY : remaining);

        // 直接用 shadow 方法，无需强转
        BlockPos pos = getBlockPos();
        Block.popResource(level, pos, cooked);

        toolStack.hurtAndBreak(1, player, (p) -> {
            if (p != null) {
                p.broadcastBreakEvent(EquipmentSlot.MAINHAND);
            }
        });
    }

    @Unique
    private static @Nullable ItemStack quartz_enhanced$getCookedVersion(ItemStack stack, Level level) {
        boolean isMeat = stack.is(FORGE_RAW_MEAT)
                || stack.is(FORGE_RAW_FISH)
                || stack.is(Items.BEEF) || stack.is(Items.PORKCHOP) || stack.is(Items.CHICKEN)
                || stack.is(Items.MUTTON) || stack.is(Items.RABBIT)
                || stack.is(Items.COD) || stack.is(Items.SALMON);
        if (!isMeat) return null;

        SimpleContainer container = new SimpleContainer(stack.copy());
        var smelting = level.getRecipeManager()
                .getRecipeFor(RecipeType.SMELTING, container, level);
        if (smelting.isPresent()) {
            ItemStack result = smelting.get().getResultItem(level.registryAccess()).copy();
            result.setCount(1);
            return result;
        }

        var smoking = level.getRecipeManager()
                .getRecipeFor(RecipeType.SMOKING, container, level);
        if (smoking.isPresent()) {
            ItemStack result = smoking.get().getResultItem(level.registryAccess()).copy();
            result.setCount(1);
            return result;
        }

        return null;
    }
}