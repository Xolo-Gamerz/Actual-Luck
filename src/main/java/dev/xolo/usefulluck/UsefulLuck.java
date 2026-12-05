package dev.xolo.usefulluck;

import dev.xolo.usefulluck.loot.ChestLootRarityTransformer;
import dev.xolo.usefulluck.loot.DropLootHandler;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;

@Mod(UsefulLuck.MOD_ID)
public final class UsefulLuck {
    public static final String MOD_ID = "usefulluck";

    public UsefulLuck() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, LuckConfig.SPEC);
        var registry = net.minecraftforge.registries.DeferredRegister.create(net.minecraftforge.registries.ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, MOD_ID);
        registry.register("ore_luck", () -> dev.xolo.usefulluck.loot.OreLuckModifier.CODEC);
        registry.register(net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        ChestLootRarityTransformer.register();
        DropLootHandler.register();
        if (Boolean.getBoolean("usefulluck.ciTests")) net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(dev.xolo.usefulluck.loot.RuntimeLootChecks::run);
    }
}
