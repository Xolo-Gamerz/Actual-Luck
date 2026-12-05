package dev.xolo.usefulluck.loot;

import dev.xolo.usefulluck.LuckConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDropsEvent;

public final class DropLootHandler {
    public static void register() {
        MinecraftForge.EVENT_BUS.addListener(DropLootHandler::onLivingDrops);
    }

    private static void onLivingDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof Player) return;
        LuckConfig.Settings settings = LuckConfig.getSettings();
        if (!settings.enableEntityQuantity()) return;
        Player killer = getResponsiblePlayer(event);
        if (killer == null) return;

        LootScaling.scaleItemEntities(event.getDrops(), event.getEntity().level(), killer.getLuck(), settings);
    }

    private static Player getResponsiblePlayer(LivingDropsEvent event) {
        Entity source = event.getSource().getEntity();
        if (source instanceof Player player) return player;

        // getKillCredit preserves vanilla's recent-player-hit attribution.
        return event.getEntity().getKillCredit() instanceof Player player ? player : null;
    }

    private DropLootHandler() {}
}
