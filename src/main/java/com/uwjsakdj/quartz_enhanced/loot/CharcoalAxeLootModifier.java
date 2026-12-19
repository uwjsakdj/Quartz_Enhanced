package com.uwjsakdj.quartz_enhanced.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.uwjsakdj.quartz_enhanced.init.tool.BlazeQuartzAxe;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import org.jetbrains.annotations.NotNull;

public class CharcoalAxeLootModifier extends LootModifier {

    public static final Codec<CharcoalAxeLootModifier> CODEC = RecordCodecBuilder.create(inst ->
            LootModifier.codecStart(inst).apply(inst, CharcoalAxeLootModifier::new)
    );

    public CharcoalAxeLootModifier(LootItemCondition[] conditionsIn) {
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
        if (tool == null || !(tool.getItem() instanceof BlazeQuartzAxe)) return generatedLoot;
        if (!BlazeQuartzAxe.isCharcoalMode(tool)) return generatedLoot;

        BlockState state = context.getParamOrNull(LootContextParams.BLOCK_STATE);
        if (state == null || !state.is(BlockTags.LOGS)) return generatedLoot;

        generatedLoot.clear();
        int fortune = tool.getEnchantmentLevel(Enchantments.BLOCK_FORTUNE);
        int count = 1 + context.getRandom().nextInt(fortune + 1);
        generatedLoot.add(new ItemStack(Items.CHARCOAL, count));

        return generatedLoot;
    }
}