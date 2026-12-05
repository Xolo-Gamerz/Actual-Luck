package dev.xolo.usefulluck.loot;
import dev.xolo.usefulluck.LuckConfig;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class LootScalingTest {
    @Test void multiplierBoundaries() {
        var s = LuckConfig.getSettings();
        assertEquals(1, LootScaling.getMultiplier(0,s));
        assertEquals(1, LootScaling.getMultiplier(-100,s));
        assertEquals(1, LootScaling.getMultiplier(Float.NaN,s));
        assertEquals(1, LootScaling.getMultiplier(1,s));
        assertEquals(2, LootScaling.getMultiplier(2,s));
        assertEquals(6, LootScaling.getMultiplier(10,s));
        assertEquals(32, LootScaling.getMultiplier(Float.MAX_VALUE,s));
    }
}
