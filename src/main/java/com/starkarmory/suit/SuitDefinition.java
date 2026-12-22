package com.starkarmory.suit;

import com.starkarmory.StarkArmory;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.UnaryOperator;
import net.minecraft.resources.ResourceLocation;

public final class SuitDefinition {
    private final String id;
    private final SuitTier tier;
    private final ModelFamily family;
    private final Palette palette;
    private final DeployType deployType;
    private final HudStyle hudStyle;
    private final List<ResourceLocation> abilities;
    private final ResourceLocation signature;
    private final Set<ModelAttachment> attachments;
    private final boolean modular;
    private final boolean legion;
    private final boolean mech;
    private final boolean nanotech;
    private final boolean sentry;
    private final boolean remotePilot;
    private final boolean nightVision;
    private final boolean palladiumReactor;
    private final boolean endgame;
    private final boolean blueprintOnly;
    private final List<String> requires;
    private final Set<SuitTrait> traits;
    private final SuitStats defaultStats;

    private SuitDefinition(SuitDefinition.Builder b) {
        this.id = b.id;
        this.tier = b.tier;
        this.family = b.family;
        this.palette = b.palette;
        this.deployType = b.deployType;
        this.hudStyle = b.hudStyle;
        this.abilities = List.copyOf(b.abilities);
        this.signature = b.signature;
        this.attachments = Set.copyOf(b.attachments);
        this.modular = b.modular;
        this.legion = b.legion;
        this.mech = b.mech;
        this.nanotech = b.nanotech;
        this.sentry = b.sentry || b.legion || b.modular || b.nanotech || b.mech || b.deployType == DeployType.AUTOCATCH || b.family == ModelFamily.WAR_MACHINE;
        this.remotePilot = b.remotePilot;
        this.nightVision = b.nightVision;
        this.palladiumReactor = b.palladiumReactor;
        this.endgame = b.endgame;
        this.blueprintOnly = b.blueprintOnly;
        this.requires = List.copyOf(b.requires);
        this.traits = b.traits.isEmpty() ? Set.of() : Set.copyOf(b.traits);
        this.defaultStats = b.stats;
    }

    public static SuitDefinition.Builder builder(String id) {
        return new SuitDefinition.Builder(id);
    }

    public String id() {
        return this.id;
    }

    public ResourceLocation location() {
        return StarkArmory.id(this.id);
    }

    public String translationKey() {
        return "suit.starkarmory." + this.id;
    }

    public SuitTier tier() {
        return this.tier;
    }

    public ModelFamily family() {
        return this.family;
    }

    public Palette palette() {
        return this.palette;
    }

    public DeployType deployType() {
        return this.deployType;
    }

    public HudStyle hudStyle() {
        return this.hudStyle;
    }

    public List<ResourceLocation> abilities() {
        return this.abilities;
    }

    public ResourceLocation signature() {
        return this.signature;
    }

    public Set<ModelAttachment> attachments() {
        return this.attachments;
    }

    public boolean modular() {
        return this.modular;
    }

    public boolean legion() {
        return this.legion;
    }

    public boolean sentry() {
        return this.sentry;
    }

    public boolean remotePilot() {
        return this.remotePilot;
    }

    public boolean mech() {
        return this.mech;
    }

    public boolean nanotech() {
        return this.nanotech;
    }

    public boolean nightVision() {
        return this.nightVision;
    }

    public boolean palladiumReactor() {
        return this.palladiumReactor;
    }

    public boolean endgame() {
        return this.endgame;
    }

    public boolean blueprintOnly() {
        return this.blueprintOnly;
    }

    public List<String> requires() {
        return this.requires;
    }

    public SuitStats defaultStats() {
        return this.defaultStats;
    }

    public Set<SuitTrait> traits() {
        return this.traits;
    }

    public boolean has(SuitTrait trait) {
        return this.traits.contains(trait);
    }

    public SuitStats stats() {
        return SuitStatsManager.get(this);
    }

    @Override
    public String toString() {
        return "Suit[" + this.id + "]";
    }

    public static final class Builder {
        private final String id;
        private SuitTier tier = SuitTier.B;
        private ModelFamily family = ModelFamily.LEGION_STANDARD;
        private Palette palette = Palette.of(10820636, 13936954, 5921376, 10479871);
        private DeployType deployType = DeployType.DRONE;
        private HudStyle hudStyle = HudStyle.JARVIS;
        private final List<ResourceLocation> abilities = new ArrayList<>();
        private ResourceLocation signature;
        private final Set<ModelAttachment> attachments = EnumSet.noneOf(ModelAttachment.class);
        private boolean modular;
        private boolean legion;
        private boolean mech;
        private boolean nanotech;
        private boolean sentry;
        private boolean remotePilot;
        private boolean nightVision = true;
        private boolean palladiumReactor;
        private boolean endgame;
        private boolean blueprintOnly;
        private final List<String> requires = new ArrayList<>();
        private final Set<SuitTrait> traits = EnumSet.noneOf(SuitTrait.class);
        private SuitStats stats = SuitStats.DEFAULT;

        private Builder(String id) {
            this.id = Objects.requireNonNull(id);
        }

        public SuitDefinition.Builder tier(SuitTier tier) {
            this.tier = tier;
            return this;
        }

        public SuitDefinition.Builder family(ModelFamily family) {
            this.family = family;
            return this;
        }

        public SuitDefinition.Builder palette(int primary, int secondary, int trim, int glow) {
            this.palette = Palette.of(primary, secondary, trim, glow);
            return this;
        }

        public SuitDefinition.Builder deploy(DeployType type) {
            this.deployType = type;
            return this;
        }

        public SuitDefinition.Builder hud(HudStyle style) {
            this.hudStyle = style;
            return this;
        }

        public SuitDefinition.Builder abilities(String... ids) {
            for (String a : ids) {
                this.abilities.add(StarkArmory.id(a));
            }

            return this;
        }

        public SuitDefinition.Builder signature(String abilityId) {
            this.signature = StarkArmory.id(abilityId);
            return this;
        }

        public SuitDefinition.Builder attach(ModelAttachment... parts) {
            this.attachments.addAll(List.of(parts));
            return this;
        }

        public SuitDefinition.Builder modular() {
            this.modular = true;
            return this;
        }

        public SuitDefinition.Builder legion() {
            this.legion = true;
            return this;
        }

        public SuitDefinition.Builder sentry() {
            this.sentry = true;
            return this;
        }

        public SuitDefinition.Builder remotePilot() {
            this.remotePilot = true;
            return this;
        }

        public SuitDefinition.Builder mech() {
            this.mech = true;
            return this;
        }

        public SuitDefinition.Builder nanotech() {
            this.nanotech = true;
            return this;
        }

        public SuitDefinition.Builder noNightVision() {
            this.nightVision = false;
            return this;
        }

        public SuitDefinition.Builder palladiumReactor() {
            this.palladiumReactor = true;
            return this;
        }

        public SuitDefinition.Builder endgame() {
            this.endgame = true;
            return this;
        }

        public SuitDefinition.Builder blueprintOnly() {
            this.blueprintOnly = true;
            return this;
        }

        public SuitDefinition.Builder requires(String... suitIds) {
            this.requires.addAll(List.of(suitIds));
            return this;
        }

        public SuitDefinition.Builder traits(SuitTrait... perks) {
            this.traits.addAll(List.of(perks));
            return this;
        }

        public SuitDefinition.Builder stats(UnaryOperator<SuitStats.Builder> edit) {
            this.stats = edit.apply(this.stats.toBuilder()).build();
            return this;
        }

        public SuitDefinition build() {
            return new SuitDefinition(this);
        }
    }
}
