package dev.xolo.usefulluck;

import net.minecraftforge.common.ForgeConfigSpec;

public final class LuckConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.BooleanValue ENABLE_CHEST_QUANTITY;
    public static final ForgeConfigSpec.BooleanValue ENABLE_ENTITY_QUANTITY;
    public static final ForgeConfigSpec.BooleanValue ENABLE_BLOCK_QUANTITY;
    public static final ForgeConfigSpec.DoubleValue QUANTITY_PER_LUCK;
    public static final ForgeConfigSpec.IntValue MAX_QUANTITY_MULTIPLIER;
    public static final ForgeConfigSpec.IntValue MAX_ADDED_STACKS;

    public static final ForgeConfigSpec.BooleanValue ENABLE_RARITY_BIAS;
    public static final ForgeConfigSpec.BooleanValue ENABLE_CHEST_RARITY;
    public static final ForgeConfigSpec.BooleanValue ENABLE_ENTITY_RARITY;
    public static final ForgeConfigSpec.BooleanValue ENABLE_BLOCK_RARITY;
    public static final ForgeConfigSpec.DoubleValue RARITY_TARGET_LUCK;
    public static final ForgeConfigSpec.DoubleValue RARITY_BIAS_STRENGTH;
    public static final ForgeConfigSpec.IntValue MAX_QUALITY_BONUS;

    public static final ForgeConfigSpec SPEC;

    public record Settings(
            boolean enableChestQuantity,
            boolean enableEntityQuantity,
            boolean enableBlockQuantity,
            double quantityPerLuck,
            int maxQuantityMultiplier,
            int maxAddedStacks,
            boolean enableRarityBias,
            boolean enableChestRarity,
            boolean enableEntityRarity,
            boolean enableBlockRarity,
            double rarityTargetLuck,
            double rarityBiasStrength,
            int maxQualityBonus
    ) {}

    private static final Settings DEFAULTS = new Settings(
            true, true, true, 0.5D, 32, 27,
            true, true, true, true, 10.0D, 1.5D, 128
    );

    static {
        BUILDER.push("quantity");
        ENABLE_CHEST_QUANTITY = BUILDER.comment("Scale generated chest loot quantities.").define("chestEnabled", true);
        ENABLE_ENTITY_QUANTITY = BUILDER.comment("Scale drops from non-player living entities.").define("entityEnabled", true);
        ENABLE_BLOCK_QUANTITY = BUILDER.comment("Scale drops from ore-tagged blocks.").define("blockEnabled", true);
        QUANTITY_PER_LUCK = BUILDER.comment("Additional quantity multiplier gained per point of Luck.").defineInRange("quantityPerLuck", 0.5D, 0.0D, 10.0D);
        MAX_QUANTITY_MULTIPLIER = BUILDER.comment("Maximum quantity multiplier.").defineInRange("maxQuantityMultiplier", 32, 1, 256);
        MAX_ADDED_STACKS = BUILDER.comment("Maximum additional stacks or dropped item entities per loot operation.").defineInRange("maxAddedStacks", 27, 0, 256);
        BUILDER.pop();

        BUILDER.push("rarity");
        ENABLE_RARITY_BIAS = BUILDER.comment("Enable Luck-based weighted loot selection adjustments.").define("enabled", true);
        ENABLE_CHEST_RARITY = BUILDER.comment("Apply rarity adjustments to chest loot.").define("chestEnabled", true);
        ENABLE_ENTITY_RARITY = BUILDER.comment("Apply rarity adjustments to entity loot.").define("entityEnabled", true);
        ENABLE_BLOCK_RARITY = BUILDER.comment("Reserved; block rarity adjustments are not currently applied.").define("blockEnabled", true);
        RARITY_TARGET_LUCK = BUILDER.comment("Luck value used to calibrate rarity adjustments.").defineInRange("targetLuck", 10.0D, 1.0D, 100.0D);
        RARITY_BIAS_STRENGTH = BUILDER.comment("Strength of the rarity adjustment.").defineInRange("biasStrength", 1.5D, 0.0D, 5.0D);
        MAX_QUALITY_BONUS = BUILDER.comment("Maximum additional quality assigned to an entry.").defineInRange("maxQualityBonus", 128, 0, 4096);
        BUILDER.pop();


        SPEC = BUILDER.build();
    }

    private static final ThreadLocal<Settings> CI_OVERRIDE = new ThreadLocal<>();

    /** Scoped, in-memory test settings; never writes the watched TOML file. */
    public static AutoCloseable overrideForCi(Settings settings) {
        if (!Boolean.getBoolean("usefulluck.ciTests")) throw new IllegalStateException("CI only");
        Settings previous = CI_OVERRIDE.get();
        CI_OVERRIDE.set(java.util.Objects.requireNonNull(settings));
        return () -> { if (previous == null) CI_OVERRIDE.remove(); else CI_OVERRIDE.set(previous); };
    }

    public static Settings getSettings() {
        Settings override = CI_OVERRIDE.get();
        if (override != null) return override;
        if (!SPEC.isLoaded()) return DEFAULTS;
        return new Settings(
                ENABLE_CHEST_QUANTITY.get(), ENABLE_ENTITY_QUANTITY.get(), ENABLE_BLOCK_QUANTITY.get(),
                QUANTITY_PER_LUCK.get(), MAX_QUANTITY_MULTIPLIER.get(), MAX_ADDED_STACKS.get(),
                ENABLE_RARITY_BIAS.get(), ENABLE_CHEST_RARITY.get(), ENABLE_ENTITY_RARITY.get(), ENABLE_BLOCK_RARITY.get(),
                RARITY_TARGET_LUCK.get(), RARITY_BIAS_STRENGTH.get(), MAX_QUALITY_BONUS.get()
        );
    }

    private LuckConfig() {}
}
