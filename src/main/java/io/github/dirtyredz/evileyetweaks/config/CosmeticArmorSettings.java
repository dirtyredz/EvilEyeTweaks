package io.github.dirtyredz.evileyetweaks.config;

import net.minecraft.world.level.GameRules;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Cosmetic armour (the absorbed Cosmetic Armor Reworked behaviour).
 *
 * @param showToOthers     send each player's cosmetic armour to clients so it replaces the worn armour's appearance;
 *                         off keeps every stored item but nobody sees cosmetics (the panel still edits them)
 * @param keepThroughDeath keep cosmetic armour on death even without {@link GameRules#RULE_KEEPINVENTORY}
 *                         (the pack, like its CAR config, uses false: cosmetics drop with the inventory)
 */
public record CosmeticArmorSettings(boolean showToOthers, boolean keepThroughDeath) {
    public static final CosmeticArmorSettings DEFAULT = new CosmeticArmorSettings(true, false);

    /** The {@code [cosmeticArmor]} section of the common config. */
    static final class Spec {
        private final ModConfigSpec.BooleanValue showToOthers;
        private final ModConfigSpec.BooleanValue keepThroughDeath;

        Spec(ModConfigSpec.Builder builder) {
            builder.push("cosmeticArmor");
            showToOthers = builder
                    .comment("Show cosmetic armour on players (it replaces the worn armour's appearance only). Turning",
                            "this off keeps every stored cosmetic item; the equipment panel still edits them.")
                    .translation("evileye_tweaks.configuration.cosmeticArmorShown")
                    .define("shown", DEFAULT.showToOthers());
            keepThroughDeath = builder
                    .comment("Keep cosmetic armour on death. When false it drops with the inventory unless keepInventory is on.")
                    .translation("evileye_tweaks.configuration.cosmeticArmorKeepThroughDeath")
                    .define("keepThroughDeath", DEFAULT.keepThroughDeath());
            builder.pop();
        }

        CosmeticArmorSettings read() {
            return new CosmeticArmorSettings(showToOthers.get(), keepThroughDeath.get());
        }
    }
}
