package dev.xolo.usefulluck.loot;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.xolo.usefulluck.LuckConfig;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.loot.LootModifier;

public final class OreLuckModifier extends LootModifier {
    public static final Codec<OreLuckModifier> CODEC = RecordCodecBuilder.create(i -> codecStart(i).apply(i, OreLuckModifier::new));
    public OreLuckModifier(LootItemCondition[] conditions) { super(conditions); }
    @Override public Codec<OreLuckModifier> codec() { return CODEC; }
    @Override protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        var state = context.getParamOrNull(LootContextParams.BLOCK_STATE);
        var tool = context.getParamOrNull(LootContextParams.TOOL);
        if (state == null || !state.is(Tags.Blocks.ORES) || tool == null || tool.isEmpty()
                || EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, tool) > 0
                || !(context.getParamOrNull(LootContextParams.THIS_ENTITY) instanceof Player player)) return loot;
        LootScaling.scaleOreOutput(loot, player.getLuck(), LuckConfig.getSettings());
        return loot;
    }
}
