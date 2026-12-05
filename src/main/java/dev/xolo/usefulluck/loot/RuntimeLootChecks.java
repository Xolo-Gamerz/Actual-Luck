package dev.xolo.usefulluck.loot;

import dev.xolo.usefulluck.LuckConfig;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.server.ServerStartedEvent;
import org.slf4j.LoggerFactory;

/** Opt-in CI checks run with initialized registries and applied mixins. */
public final class RuntimeLootChecks {
    private RuntimeLootChecks() {}
    public static void run(ServerStartedEvent event) {
        if (!Boolean.getBoolean("usefulluck.ciTests")) return;
        long start = System.nanoTime();
        var settings = LuckConfig.getSettings();
        check(settings.enableChestQuantity(), "CI chest scaling enabled");
        var level = event.getServer().overworld();
        var table = LootTable.lootTable().setParamSet(LootContextParamSets.CHEST)
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1))
                        .add(LootItem.lootTableItem(Items.DIAMOND))).build();
        for (float luck : new float[]{0, -10, 10, 201, Float.MAX_VALUE}) {
            var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                    .withLuck(luck).create(LootContextParamSets.CHEST);
            var chest = new SimpleContainer(27);
            table.fill(chest, params, 12345L);
            int expected = Math.max(1, Math.min(settings.maxQuantityMultiplier(),
                    (int)Math.min(Integer.MAX_VALUE, 1 + Math.floor(Math.max(0, luck) * settings.quantityPerLuck()))));
            int count = 0;
            for (int i = 0; i < chest.getContainerSize(); i++) {
                var item = chest.getItem(i);
                if (!item.isEmpty()) {
                    check(item.is(Items.DIAMOND), "unexpected chest item");
                    check(item.getCount() <= item.getMaxStackSize(), "oversized chest stack");
                    count += item.getCount();
                }
            }
            check(count == expected, "actual chest fill luck=" + luck + " expected=" + expected + " got=" + count);
        }
        var stacks = new ObjectArrayList<ItemStack>();
        stacks.add(new ItemStack(Items.DIAMOND, 32));
        stacks.add(new ItemStack(Items.DIAMOND_SWORD));
        LootScaling.scaleContainerOutput(stacks, 201, 2, settings);
        check(stacks.size() == 2 && stacks.get(0).getCount() == 64 && stacks.get(1).getCount() == 1,
                "capacity and unstackable protection");
        // Use the actual vanilla block loot pipeline, including registered GLMs.
        var player = net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(level);
        var attribute = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.LUCK);
        check(attribute != null, "fake player Luck attribute");
        double originalLuck = attribute.getBaseValue();
        try {
            var diamond = net.minecraft.world.level.block.Blocks.DIAMOND_ORE.defaultBlockState();
            var stone = net.minecraft.world.level.block.Blocks.STONE.defaultBlockState();
            var pick = new ItemStack(Items.DIAMOND_PICKAXE);
            attribute.setBaseValue(0);
            check(blockCount(level, player, diamond, pick, Items.DIAMOND) == 1, "vanilla ore baseline");
            attribute.setBaseValue(10);
            check(blockCount(level, player, diamond, pick, Items.DIAMOND) == 6, "registered ore modifier");
            check(blockCount(level, player, stone, pick, Items.COBBLESTONE) == 1, "ordinary block exclusion");
            // Post real Forge drop events using deterministic captured loot.
            var cow = net.minecraft.world.entity.EntityType.COW.create(level);
            check(cow != null, "cow created");
            var drops = new java.util.ArrayList<net.minecraft.world.entity.item.ItemEntity>();
            drops.add(new net.minecraft.world.entity.item.ItemEntity(level, 0, 64, 0, new ItemStack(Items.LEATHER, 2)));
            var source = level.damageSources().playerAttack(player);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(
                    new net.minecraftforge.event.entity.living.LivingDropsEvent(cow, source, drops, 0, true));
            check(drops.stream().mapToInt(e -> e.getItem().getCount()).sum() == 12, "player-attributed mob drops");
            drops.clear();
            drops.add(new net.minecraft.world.entity.item.ItemEntity(level, 0, 64, 0, new ItemStack(Items.LEATHER, 2)));
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(
                    new net.minecraftforge.event.entity.living.LivingDropsEvent(cow, level.damageSources().generic(), drops, 0, false));
            check(drops.stream().mapToInt(e -> e.getItem().getCount()).sum() == 2, "natural mob death exclusion");
            try (var ignored = LuckConfig.overrideForCi(quantitySettings(settings, true, false, true))) {
                drops.clear();
                drops.add(new net.minecraft.world.entity.item.ItemEntity(level, 0, 64, 0, new ItemStack(Items.LEATHER, 2)));
                net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(
                        new net.minecraftforge.event.entity.living.LivingDropsEvent(cow, source, drops, 0, true));
                check(drops.stream().mapToInt(e -> e.getItem().getCount()).sum() == 2, "disabled entity quantity");
            }
            try (var ignored = LuckConfig.overrideForCi(quantitySettings(settings, true, true, false))) {
                check(blockCount(level, player, diamond, pick, Items.DIAMOND) == 1, "disabled ore quantity");
            }
            var silk = pick.copy();
            silk.enchant(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH, 1);
            check(blockCount(level, player, diamond, silk, Items.DIAMOND_ORE) == 1, "Silk Touch exclusion");
        } catch (Exception e) {
            throw new IllegalStateException("CI mob or ore checks failed", e);
        } finally {
            attribute.setBaseValue(originalLuck);
        }

        try (var ignored = LuckConfig.overrideForCi(quantitySettings(settings, false, true, true))) {
            var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                    .withLuck(201).create(LootContextParamSets.CHEST);
            var chest = new SimpleContainer(27);
            table.fill(chest, params, 12345L);
            int total = 0;
            for (int i = 0; i < chest.getContainerSize(); i++) total += chest.getItem(i).getCount();
            check(total == 1, "disabled chest quantity");
        } catch (Exception e) { throw new IllegalStateException("CI chest config check failed", e); }
        for (String path : new String[]{"ci/rarity", "ci/fishing", "ci/archaeology"}) {
        var rarityTable = event.getServer().getLootData().getLootTable(new net.minecraft.resources.ResourceLocation("usefulluck", path));
        var pools = ((dev.xolo.usefulluck.mixin.LootTableAccessor)(Object)rarityTable).usefulluck$getPools();
        check(pools.size() == 1, "datapack loot table loaded");
        var entries = ((dev.xolo.usefulluck.mixin.LootPoolAccessor)(Object)pools.get(0)).usefulluck$getEntries();
        check(entries.length == 2, "datapack entries loaded");
        var common = (dev.xolo.usefulluck.mixin.LootPoolSingletonContainerAccessor)(Object)entries[0];
        var rare = (dev.xolo.usefulluck.mixin.LootPoolSingletonContainerAccessor)(Object)entries[1];
        check(common.usefulluck$getWeight() == 100 && common.usefulluck$getQuality() == 0, "common weight unchanged");
        check(rare.usefulluck$getWeight() == 1 && rare.usefulluck$getQuality() == 15, "rare quality bonus applied: " + path);
        }

        for (int i = 0; i < 10000; i++) {
            var sample = new ObjectArrayList<ItemStack>();
            sample.add(new ItemStack(Items.DIAMOND, 64));
            LootScaling.scaleContainerOutput(sample, Float.MAX_VALUE, 27, settings);
            check(sample.size() == 27, "exact bounded allocation");
            check(sample.stream().mapToInt(ItemStack::getCount).sum() == 1728, "exact bounded quantity");
            for (var stack : sample) check(stack.getCount() <= stack.getMaxStackSize(), "stack size bound");
        }
        LoggerFactory.getLogger("UsefulLuck/CI").info("USEFULLUCK_RUNTIME_TESTS_PASSED in {} ms", (System.nanoTime()-start)/1000000);
    }
    private static LuckConfig.Settings quantitySettings(LuckConfig.Settings s, boolean chest, boolean entity, boolean block) {
        return new LuckConfig.Settings(chest, entity, block, s.quantityPerLuck(), s.maxQuantityMultiplier(), s.maxAddedStacks(),
                s.enableRarityBias(), s.enableChestRarity(), s.enableEntityRarity(), s.enableBlockRarity(),
                s.rarityTargetLuck(), s.rarityBiasStrength(), s.maxQualityBonus());
    }
    private static int blockCount(net.minecraft.server.level.ServerLevel level,
            net.minecraft.world.entity.player.Player player,
            net.minecraft.world.level.block.state.BlockState state, ItemStack tool,
            net.minecraft.world.item.Item expected) {
        var params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .withParameter(LootContextParams.TOOL, tool)
                .withParameter(LootContextParams.THIS_ENTITY, player);
        var drops = state.getDrops(params);
        int total = 0;
        for (var item : drops) {
            check(item.is(expected), "unexpected block drop");
            total += item.getCount();
        }
        return total;
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new IllegalStateException("Useful Luck runtime regression: " + message);
    }
}
