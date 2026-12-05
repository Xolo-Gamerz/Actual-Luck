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
        for (int i = 0; i < 10000; i++) {
            var sample = new ObjectArrayList<ItemStack>();
            sample.add(new ItemStack(Items.DIAMOND, 64));
            LootScaling.scaleContainerOutput(sample, Float.MAX_VALUE, 27, settings);
            check(sample.size() <= 27, "stack allocation bound");
            for (var stack : sample) check(stack.getCount() <= stack.getMaxStackSize(), "stack size bound");
        }
        LoggerFactory.getLogger("UsefulLuck/CI").info("USEFULLUCK_RUNTIME_TESTS_PASSED in {} ms", (System.nanoTime()-start)/1000000);
    }
    private static void check(boolean condition, String message) {
        if (!condition) throw new IllegalStateException("Useful Luck runtime regression: " + message);
    }
}
