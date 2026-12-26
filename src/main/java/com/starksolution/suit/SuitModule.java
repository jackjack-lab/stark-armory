package com.starksolution.suit;

import java.util.Locale;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public enum SuitModule {
    STANDARD(Set.of()),
    STEALTH(Set.of(SuitTrait.SILENT_STEPS)),
    HEAVY(Set.of(SuitTrait.HEAVY)),
    SPACE(Set.of(SuitTrait.SPACE_FLIGHT, SuitTrait.VOID_RESCUE, SuitTrait.FREEZE_IMMUNE));

    private static final String TAG = "Module";
    private final Set<SuitTrait> traits;

    SuitModule(Set<SuitTrait> traits) {
        this.traits = traits;
    }

    public boolean grants(SuitTrait trait) {
        return this.traits.contains(trait);
    }

    public SuitModule next() {
        return values()[(this.ordinal() + 1) % values().length];
    }

    public Component displayName() {
        return Component.translatable("module.starkarmory." + this.name().toLowerCase(Locale.ROOT));
    }

    public static SuitModule of(ItemStack chest) {
        String name = chest.hasTag() ? chest.getTag().getString("Module") : "";

        for (SuitModule module : values()) {
            if (module.name().equals(name)) {
                return module;
            }
        }

        return STANDARD;
    }

    public static void set(ItemStack chest, SuitModule module) {
        if (module == STANDARD) {
            chest.removeTagKey("Module");
        } else {
            chest.getOrCreateTag().putString("Module", module.name());
        }
    }
}
