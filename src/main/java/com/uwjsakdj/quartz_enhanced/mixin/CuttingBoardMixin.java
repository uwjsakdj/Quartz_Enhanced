package com.uwjsakdj.quartz_enhanced.mixin;

import com.uwjsakdj.quartz_enhanced.init.tool.BlazeQuartzKnife;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.SmokingRecipe;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.minecraftforge.items.wrapper.RecipeWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vectorwing.farmersdelight.common.crafting.CuttingBoardRecipe;
import vectorwing.farmersdelight.common.registry.ModRecipeTypes;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Pseudo
@Mixin(targets = "vectorwing.farmersdelight.common.block.entity.CuttingBoardBlockEntity")
public abstract class CuttingBoardMixin {

    @Inject(method = "processStoredItemUsingTool", at = @At("HEAD"), cancellable = true)
    private void quartz_enhanced$onCuttingProcess(ItemStack toolStack, Player player, CallbackInfoReturnable<Boolean> cir) {
        if (!(toolStack.getItem() instanceof BlazeQuartzKnife)) {
            return;
        }

        BlockEntity self = (BlockEntity) (Object) this;
        Level level = self.getLevel();
        if (level == null || level.isClientSide) {
            return;
        }

        ItemStack stored = quartz_enhanced$getStoredItem();
        if (stored == null || stored.isEmpty()) {
            return;
        }

        // 构造配方匹配容器
        SimpleContainer simpleContainer = new SimpleContainer(stored.copy());
        RecipeWrapper recipeWrapper = new RecipeWrapper(new InvWrapper(simpleContainer));

        // 查询匹配的切割配方
        List<CuttingBoardRecipe> allRecipes = level.getRecipeManager()
                .getAllRecipesFor(ModRecipeTypes.CUTTING.get());
        Optional<CuttingBoardRecipe> recipeOpt = allRecipes.stream()
                .filter(r -> r.matches(recipeWrapper, level))
                .findFirst();

        if (recipeOpt.isEmpty()) {
            return;
        }

        CuttingBoardRecipe recipe = recipeOpt.get();
        BlockPos pos = self.getBlockPos();
        RegistryAccess registryAccess = level.registryAccess();

        // 工具标签校验
        Ingredient toolRequirement = recipe.getTool();
        if (!toolRequirement.test(toolStack)) {
            return;
        }

        // 时运等级读取
        int fortuneLevel = toolStack.getEnchantmentLevel(Enchantments.BLOCK_FORTUNE);

        // 读取所有带概率的产物（主产物概率1.0 + 副产物带概率）
        List<quartz_enhanced$ChanceResultWrapper> results = quartz_enhanced$getRollableResults(recipe);
        if (results.isEmpty()) {
            return;
        }

        // 产物处理：自动替换为烧炼结果
        for (quartz_enhanced$ChanceResultWrapper result : results) {
            ItemStack originalOutput = result.stack().copy();
            ItemStack smeltedOutput = quartz_enhanced$getCookedResult(originalOutput, level, registryAccess);
            ItemStack finalOutput = smeltedOutput.isEmpty() ? originalOutput : smeltedOutput;
            finalOutput.setCount(originalOutput.getCount());

            // 时运修正掉落概率
            float adjustedChance = Math.min(result.chance() + fortuneLevel * 0.1F, 1.0F);
            if (level.random.nextFloat() < adjustedChance) {
                Block.popResource(level, pos, finalOutput);
            }
        }

        // 消耗砧板物品
        stored.shrink(1);
        quartz_enhanced$setStoredItem(stored.isEmpty() ? ItemStack.EMPTY : stored);

        // 播放切割音效
        SoundSource soundSource = player != null ? player.getSoundSource() : SoundSource.BLOCKS;
        level.playSound(null, pos, SoundEvents.WOOD_HIT, soundSource, 1.0F, 1.0F);

        // 消耗工具耐久（兼容玩家/发射器双场景）
        quartz_enhanced$damageTool(toolStack, player, level);

        // 终止原版切割逻辑
        cir.setReturnValue(true);
    }

    // ====================== 配方产物读取 ======================

    @Unique
    private record quartz_enhanced$ChanceResultWrapper(ItemStack stack, float chance) {}

    @Unique
    private List<quartz_enhanced$ChanceResultWrapper> quartz_enhanced$getRollableResults(CuttingBoardRecipe recipe) {
        List<quartz_enhanced$ChanceResultWrapper> resultList = new ArrayList<>();
        try {
            Method method = recipe.getClass().getMethod("getRollableResults");
            method.setAccessible(true);
            List<?> rawList = (List<?>) method.invoke(recipe);

            if (rawList == null || rawList.isEmpty()) {
                return resultList;
            }

            Class<?> chanceResultClass = rawList.get(0).getClass();
            Method stackMethod = quartz_enhanced$findMethod(chanceResultClass,
                    new String[]{"stack", "getStack", "getResult", "getItemStack", "result"});
            Method chanceMethod = quartz_enhanced$findMethod(chanceResultClass,
                    new String[]{"chance", "getChance", "getProbability", "probability"});

            if (stackMethod == null || chanceMethod == null) {
                return resultList;
            }

            stackMethod.setAccessible(true);
            chanceMethod.setAccessible(true);

            for (Object raw : rawList) {
                ItemStack stack = (ItemStack) stackMethod.invoke(raw);
                float chance = (float) chanceMethod.invoke(raw);
                resultList.add(new quartz_enhanced$ChanceResultWrapper(stack, chance));
            }
        } catch (Exception ignored) {
        }
        return resultList;
    }

    // ====================== 烧炼配方查询 ======================

    @Unique
    private ItemStack quartz_enhanced$getCookedResult(ItemStack input, Level level, RegistryAccess registryAccess) {
        SimpleContainer container = new SimpleContainer(input);

        // 优先匹配烟熏配方
        Optional<SmokingRecipe> smokingOpt = level.getRecipeManager()
                .getRecipeFor(RecipeType.SMOKING, container, level);
        if (smokingOpt.isPresent()) {
            return smokingOpt.get().assemble(container, registryAccess);
        }

        // 回退匹配熔炉配方
        Optional<SmeltingRecipe> smeltingOpt = level.getRecipeManager()
                .getRecipeFor(RecipeType.SMELTING, container, level);
        return smeltingOpt.map(recipe -> recipe.assemble(container, registryAccess))
                .orElse(ItemStack.EMPTY);
    }

    // ====================== 通用工具方法 ======================

    @Unique
    private Method quartz_enhanced$findMethod(Class<?> clazz, String[] methodNames) {
        for (String name : methodNames) {
            try {
                return clazz.getMethod(name);
            } catch (NoSuchMethodException ignored) {
            }
        }
        return null;
    }

    @Unique
    private void quartz_enhanced$damageTool(ItemStack toolStack, Player player, Level level) {
        if (player != null) {
            toolStack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        } else {
            if (!toolStack.isDamageableItem()) {
                return;
            }
            int unbreakingLevel = toolStack.getEnchantmentLevel(Enchantments.UNBREAKING);
            if (unbreakingLevel > 0 && level.random.nextFloat() < (float) unbreakingLevel / (unbreakingLevel + 1)) {
                return;
            }
            toolStack.setDamageValue(toolStack.getDamageValue() + 1);
            if (toolStack.getDamageValue() >= toolStack.getMaxDamage()) {
                toolStack.shrink(1);
                toolStack.setDamageValue(0);
            }
        }
    }

    // ====================== 砧板物品读写 ======================

    @Unique
    private ItemStack quartz_enhanced$getStoredItem() {
        try {
            Method method = getClass().getMethod("getStoredItem");
            method.setAccessible(true);
            ItemStack result = (ItemStack) method.invoke(this);
            return result != null ? result : ItemStack.EMPTY;
        } catch (Exception e) {
            return quartz_enhanced$scanStoredField();
        }
    }

    @Unique
    private void quartz_enhanced$setStoredItem(ItemStack stack) {
        try {
            Method method = getClass().getMethod("setStoredItem", ItemStack.class);
            method.setAccessible(true);
            method.invoke(this, stack);
        } catch (Exception ignored) {
        }
    }

    @Unique
    private ItemStack quartz_enhanced$scanStoredField() {
        Class<?> currentClass = getClass();
        while (currentClass != null && currentClass != BlockEntity.class) {
            for (Field field : currentClass.getDeclaredFields()) {
                try {
                    field.setAccessible(true);
                    if (field.getType() == ItemStack.class) {
                        ItemStack result = (ItemStack) field.get(this);
                        return result != null ? result : ItemStack.EMPTY;
                    }
                } catch (Exception ignored) {
                }
            }
            currentClass = currentClass.getSuperclass();
        }
        return ItemStack.EMPTY;
    }
}
