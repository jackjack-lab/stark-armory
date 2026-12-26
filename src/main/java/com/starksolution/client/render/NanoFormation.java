package com.starksolution.client.render;

import com.starksolution.suit.SuitTrait;
import com.starksolution.config.CommonConfig;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.recall.NanoTiming;
import com.starksolution.recall.SuitAssembly;
import com.starksolution.recall.SuitPiece;
import com.starksolution.suit.DeployType;
import com.starksolution.suit.SuitDefinition;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/** Follows the nanotech front on every wearer: which pieces are forming or melting, and how far they are. */
public final class NanoFormation {
    private static final float FORGET_AFTER = 5.0F;
    private static final SuitPiece[] PARTS = SuitPiece.values();
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final Map<Long, Track> TRACKS = new HashMap<>();
    private static final Map<Integer, HelmetTrack> HELMETS = new HashMap<>();
    /** Slots seen without a nanotech piece in the last tick, by the same key as the tracks. */
    private static final Set<Long> EMPTY = new HashSet<>();

    /** One piece on its way. progress runs from 0 to 1 over the piece itself, step picks the mask. */
    public record Cut(int step, NanoFront.Way way, float progress) {
        /** A helmet drawn all the way back into the collar. */
        private static final Cut GONE = new Cut(-1, NanoFront.Way.HELMET, 0.0F);

        public boolean gone() {
            return this.step < 0;
        }

        public boolean melt() {
            return this.way == NanoFront.Way.MELT;
        }

        /** The fresh plates stand out a little, then settle. */
        public float swell() {
            if (this.way == NanoFront.Way.HELMET) {
                return 1.0F;
            }

            return this.melt() ? 1.0F - 0.04F * this.progress : 1.0F + 0.05F * Mth.sin(this.progress * Mth.PI);
        }
    }

    private NanoFormation() {
    }

    public static boolean applies(SuitDefinition suit) {
        return suit.nanotech() || suit.deployType() == DeployType.NANO || suit.deployType() == DeployType.EXTREMIS;
    }

    /** Helmets that open cell by cell instead of lifting a faceplate. */
    public static boolean retracts(SuitDefinition suit) {
        return applies(suit) || suit.has(SuitTrait.RETRACTABLE_HELMET);
    }

    /** 0 = shut, 1 = gone into the collar. Changing one's mind half way turns the front around where it is. */
    public static float helmetOpen(Entity entity, ItemStack stack, float now) {
        float wanted = SuitArmorItem.isFaceplateOpen(stack) ? 1.0F : 0.0F;
        HelmetTrack track = HELMETS.get(entity.getId());
        if (track == null || track.item != stack.getItem() || now - track.seen > FORGET_AFTER) {
            if (HELMETS.size() > 64) {
                HELMETS.values().removeIf(old -> now - old.seen > 100.0F);
            }

            track = new HelmetTrack(stack.getItem(), wanted);
            HELMETS.put(entity.getId(), track);
        } else {
            track.open = Mth.approach(track.open, wanted, Math.max(0.0F, now - track.seen) / CommonConfig.NANO_HELMET_TICKS.get());
        }

        track.seen = now;
        return track.open;
    }

    /** Null while the helmet is simply shut. */
    @Nullable
    public static Cut helmet(Entity entity, ItemStack stack, float now) {
        float shut = 1.0F - helmetOpen(entity, stack, now);
        if (shut >= 1.0F) {
            return null;
        }

        return shut <= 0.0F ? Cut.GONE : new Cut((int)(shut * NanoFront.HELMET_STEPS), NanoFront.Way.HELMET, shut);
    }

    public static float now() {
        return (float)Util.getMillis() / 50.0F;
    }

    /** Pieces still on their way, by ordinal; null when everything in the slot is settled. */
    @Nullable
    public static Cut[] progress(Entity entity, EquipmentSlot slot, ItemStack stack, float now) {
        long key = (long)entity.getId() << 4 | slot.ordinal();
        int visible = SuitAssembly.visibleMask(stack, slot);
        int retracting = SuitAssembly.retracting(stack) & visible;
        Track track = TRACKS.get(key);
        if (track == null || track.item != stack.getItem() || now - track.seen > FORGET_AFTER) {
            if (TRACKS.size() > 64) {
                TRACKS.values().removeIf(old -> now - old.seen > 100.0F);
            }

            track = new Track(stack.getItem());
            // A slot this client just saw empty is being formed now, even when its item arrives in one go (legs, boots, helmet).
            boolean fresh = EMPTY.contains(key);
            track.visible = !fresh && SuitAssembly.isComplete(stack) && retracting == 0 ? visible : 0;
            TRACKS.put(key, track);
        }

        Cut[] out = null;

        for (SuitPiece piece : PARTS) {
            int i = piece.ordinal();
            int bit = piece.bit();
            if ((visible & ~track.visible & bit) != 0) {
                track.formed[i] = now;
            }

            if ((retracting & ~track.retracting & bit) != 0) {
                track.retract[i] = now;
            } else if ((retracting & bit) == 0) {
                track.retract[i] = Float.NaN;
            }

            Cut cut = null;
            if ((visible & bit) != 0 && !Float.isNaN(track.retract[i])) {
                float share = Mth.clamp((now - track.retract[i]) / CommonConfig.NANO_MELT_TICKS.get(), 0.0F, 0.999F);
                cut = new Cut((int)(share * NanoFront.MELT_STEPS), NanoFront.Way.MELT, share);
            } else if ((visible & bit) != 0 && !Float.isNaN(track.formed[i])) {
                float start = NanoTiming.start(piece) / NanoTiming.FORM_REACH;
                float end = Math.min(1.0F, (NanoTiming.end(piece) + 0.12F) / NanoTiming.FORM_REACH);
                float share = start + (now - track.formed[i]) / CommonConfig.NANO_FORM_TICKS.get();
                if (share >= end) {
                    track.formed[i] = Float.NaN;
                } else {
                    cut = new Cut((int)(share * NanoFront.FORM_STEPS), NanoFront.Way.FORM, (share - start) / (end - start));
                }
            }

            if (cut != null) {
                if (out == null) {
                    out = new Cut[PARTS.length];
                }

                out[i] = cut;
            }
        }

        track.visible = visible;
        track.retracting = retracting;
        track.seen = now;
        return out;
    }

    /** Keeps the clocks running for wearers nobody is drawing, such as oneself in first person, and sheds a few sparks. */
    public static void tick(ClientLevel level) {
        float now = now();
        Set<Long> empty = new HashSet<>();

        for (Player player : level.players()) {
            ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
            if (helmet.getItem() instanceof SuitArmorItem armor && retracts(armor.definition())) {
                Cut cut = helmet(player, helmet, now);
                if (cut != null && !cut.gone()) {
                    Cut[] cuts = new Cut[PARTS.length];
                    cuts[SuitPiece.HELMET.ordinal()] = cut;
                    sparks(level, player, EquipmentSlot.HEAD, cuts, armor.definition());
                    sparks(level, player, EquipmentSlot.HEAD, cuts, armor.definition());
                }
            } else {
                HELMETS.remove(player.getId());
            }

            for (EquipmentSlot slot : SLOTS) {
                ItemStack stack = player.getItemBySlot(slot);
                if (stack.getItem() instanceof SuitArmorItem armor && applies(armor.definition())) {
                    Cut[] cuts = progress(player, slot, stack, now);
                    if (cuts != null) {
                        sparks(level, player, slot, cuts, armor.definition());
                    }
                } else if (player.tickCount > 20) {
                    // Not right after joining or changing dimension, when the equipment has yet to arrive.
                    long key = (long)player.getId() << 4 | slot.ordinal();
                    TRACKS.remove(key);
                    empty.add(key);
                }
            }
        }

        EMPTY.clear();
        EMPTY.addAll(empty);
    }

    /** From 0 to 1 and back while the front is on the arms: in first person they are raised to be seen. */
    public static float armsRaised(Player player) {
        ItemStack stack = player.getItemBySlot(EquipmentSlot.CHEST);
        if (stack.getItem() instanceof SuitArmorItem armor && applies(armor.definition())) {
            Cut[] cuts = progress(player, EquipmentSlot.CHEST, stack, now());
            Cut arm = cuts == null ? null : cuts[SuitPiece.RIGHT_ARM.ordinal()];
            if (arm != null) {
                return Mth.clamp(Math.min(arm.progress(), 1.0F - arm.progress()) * 6.0F, 0.0F, 1.0F);
            }
        }

        return 0.0F;
    }

    private static void sparks(ClientLevel level, Player player, EquipmentSlot slot, Cut[] cuts, SuitDefinition suit) {
        Minecraft mc = Minecraft.getInstance();
        boolean inHead = player == mc.player && mc.options.getCameraType().isFirstPerson();
        if (player.isInvisible() || inHead && slot == EquipmentSlot.HEAD) {
            return;
        }

        RandomSource random = level.random;
        int rgb = suit.palette().glow();
        DustParticleOptions dust = new DustParticleOptions(
            new Vector3f((rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F), 0.45F
        );

        for (SuitPiece piece : SuitPiece.BODY) {
            Cut cut = cuts[piece.ordinal()];
            if (cut != null && piece.covers(slot) && random.nextInt(3) != 0) {
                double half = piece == SuitPiece.LEFT_BOOT || piece == SuitPiece.RIGHT_BOOT ? 0.15 : 0.35;
                // The helmet closes upwards, everything else runs down; melting drains back the other way.
                double along = (piece == SuitPiece.HELMET ? 2.0F * cut.progress() - 1.0F : 1.0F - 2.0F * cut.progress()) * (cut.melt() ? -half : half);
                double angle = random.nextDouble() * Math.PI * 2.0;
                double radius = piece == SuitPiece.CHEST ? 0.08 + 0.25 * (cut.melt() ? 1.0F - cut.progress() : cut.progress()) : 0.17;
                Vec3 at = piece.anchor(player).add(Math.cos(angle) * radius, along, Math.sin(angle) * radius);
                level.addParticle(dust, at.x, at.y, at.z, 0.0, 0.0, 0.0);
            }
        }
    }

    public static void clear() {
        TRACKS.clear();
        HELMETS.clear();
        EMPTY.clear();
    }

    private static final class HelmetTrack {
        final Item item;
        float open;
        float seen;

        HelmetTrack(Item item, float open) {
            this.item = item;
            this.open = open;
        }
    }

    private static final class Track {
        final Item item;
        int visible;
        int retracting;
        float seen;
        final float[] formed = new float[PARTS.length];
        final float[] retract = new float[PARTS.length];

        Track(Item item) {
            this.item = item;
            Arrays.fill(this.formed, Float.NaN);
            Arrays.fill(this.retract, Float.NaN);
        }
    }
}
