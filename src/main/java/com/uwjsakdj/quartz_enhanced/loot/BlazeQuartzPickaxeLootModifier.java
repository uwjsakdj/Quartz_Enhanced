package com.uwjsakdj.quartz_enhanced.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.uwjsakdj.quartz_enhanced.init.tool.BlazeQuartzPickaxe;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import org.jetbrains.annotations.NotNull;

public class BlazeQuartzPickaxeLootModifier extends LootModifier {

    public static final Codec<BlazeQuartzPickaxeLootModifier> CODEC = RecordCodecBuilder.create(inst ->
            LootModifier.codecStart(inst).apply(inst, BlazeQuartzPickaxeLootModifier::new)
    );

    public BlazeQuartzPickaxeLootModifier(LootItemCondition[] conditionsIn) {
        super(conditionsIn);
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }

    @Override
    protected @NotNull ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        Player player = context.getParamOrNull(LootContextParams.THIS_ENTITY) instanceof Player p ? p : null;
        if (player == null) return generatedLoot;

        ItemStack tool = context.getParamOrNull(LootContextParams.TOOL);
        if (tool == null || !(tool.getItem() instanceof BlazeQuartzPickaxe)) return generatedLoot;

        BlockState state = context.getParamOrNull(LootContextParams.BLOCK_STATE);
        if (state == null) return generatedLoot;

        // 仅对矿物生效（#forge:ores 标签）
        if (!state.is(Tags.Blocks.ORES)) return generatedLoot;

        // 精准采集时不做冶炼
        if (tool.getEnchantmentLevel(Enchantments.SILK_TOUCH) > 0) return generatedLoot;

        // 使用 SimpleContainer 包装物品栈，再查询熔炉配方
        context.getLevel();
        ItemStack blockStack = new ItemStack(state.getBlock().asItem());
        SimpleContainer container = new SimpleContainer(blockStack);

        var recipe = context.getLevel().getRecipeManager()
                .getRecipeFor(RecipeType.SMELTING, container, context.getLevel());
        if (recipe.isEmpty()) return generatedLoot;

        ItemStack smelted = recipe.get().getResultItem(context.getLevel().registryAccess()).copy();
        if (smelted.isEmpty()) return generatedLoot;

        // 时运影响数量
        int fortune = tool.getEnchantmentLevel(Enchantments.BLOCK_FORTUNE);
        int count = 1 + context.getRandom().nextInt(fortune + 1);

        // 替换掉落物
        generatedLoot.clear();
        smelted.setCount(count);
        generatedLoot.add(smelted);

        return generatedLoot;
    }
}