package com.starkarmory.client.render;

import com.starkarmory.recall.SuitAssembly;
import com.starkarmory.recall.SuitPiece;
import com.starkarmory.suit.DeployType;
import com.starkarmory.suit.SuitDefinition;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;

public final class NanoFormation {
    public static final float FORM_TICKS = 7.0F;
    public static final float RETRACT_TICKS = 4.0F;
    private static final float FORGET_AFTER = 5.0F;
    private static final float MIN_SCALE = 0.02F;
    private static final SuitPiece[] PARTS = SuitPiece.values();
    private static final Map<Long, NanoFormation.Track> TRACKS = new HashMap<>();

    private NanoFormation() {
    }

    public static boolean applies(SuitDefinition suit) {
        return suit.nanotech() || suit.deployType() == DeployType.NANO || suit.deployType() == DeployType.EXTREMIS;
    }

    public static float now() {
        return (float)Util.getMillis() / 50.0F;
    }

    @Nullable
    public static float[] progress(Entity entity, EquipmentSlot slot, ItemStack stack, float now) {
        long key = (long)entity.getId() << 4 | slot.ordinal();
        int visible = SuitAssembly.visibleMask(stack, slot);
        int retracting = SuitAssembly.retracting(stack) & visible;
        NanoFormation.Track track = TRACKS.get(key);
        if (track == null || track.item != stack.getItem() || now - track.seen > 5.0F) {
            if (TRACKS.size() > 64) {
                TRACKS.values().removeIf(old -> now - old.seen > 100.0F);
            }

            track = new NanoFormation.Track(stack.getItem());
            track.visible = SuitAssembly.isComplete(stack) && retracting == 0 ? visible : 0;
            TRACKS.put(key, track);
        }

        int formedNow = visible & ~track.visible;
        int retractNow = retracting & ~track.retracting;
        float[] out = null;

        for (SuitPiece piece : PARTS) {
            int i = piece.ordinal();
            int bit = piece.bit();
            if ((formedNow & bit) != 0) {
                track.formed[i] = now;
            }

            if ((retractNow & bit) != 0) {
                track.retract[i] = now;
            }

            if ((retracting & bit) == 0) {
                track.retract[i] = Float.NaN;
            }

            float p = 1.0F;
            if (!Float.isNaN(track.retract[i])) {
                p = 1.0F - Mth.clamp((now - track.retract[i]) / 4.0F, 0.0F, 1.0F);
            } else if (!Float.isNaN(track.formed[i])) {
                p = Mth.clamp((now - track.formed[i]) / 7.0F, 0.0F, 1.0F);
                if (p >= 1.0F) {
                    track.formed[i] = Float.NaN;
                }
            }

            if (p < 1.0F) {
                if (out == null) {
                    out = new float[PARTS.length];
                    Arrays.fill(out, 1.0F);
                }

                out[i] = p;
            }
        }

        track.visible = visible;
        track.retracting = retracting;
        track.seen = now;
        return out;
    }

    public static void growth(BakedGeoModel model, EquipmentSlot slot, float[] parts, Map<String, float[]> out) {
        for (SuitPiece piece : SuitPiece.of(slot)) {
            float p = parts[piece.ordinal()];
            if (!(p >= 1.0F)) {
                switch (piece) {
                    case CHEST:
                        float[] reactor = bounds(model, "reactor");
                        float[] chest = reactor != null ? reactor : bounds(model, "chest");
                        if (chest != null) {
                            Vector3f at = new Vector3f((chest[0] + chest[3]) / 2.0F, (chest[1] + chest[4]) / 2.0F, (chest[2] + chest[5]) / 2.0F);
                            float s = scale(ease(p));
                            out.put("chest", transform(at, s, s, s));
                            if (reactor != null) {
                                out.put("reactor", transform(at, 1.0F / s, 1.0F / s, 1.0F / s));
                            }
                        }
                        break;
                    case LEFT_ARM:
                        sleeve(model, "left_arm", p, out);
                        break;
                    case RIGHT_ARM:
                        sleeve(model, "right_arm", p, out);
                        break;
                    case LEFT_GLOVE:
                        if (parts[SuitPiece.LEFT_ARM.ordinal()] >= 1.0F) {
                            sleeve(model, "left_hand", p, out);
                        }
                        break;
                    case RIGHT_GLOVE:
                        if (parts[SuitPiece.RIGHT_ARM.ordinal()] >= 1.0F) {
                            sleeve(model, "right_hand", p, out);
                        }
                        break;
                    case LEFT_LEG:
                        sleeve(model, "left_leg", p, out);
                        break;
                    case RIGHT_LEG:
                        sleeve(model, "right_leg", p, out);
                        break;
                    case LEFT_BOOT:
                        sleeve(model, "left_boot", p, out);
                        break;
                    case RIGHT_BOOT:
                        sleeve(model, "right_boot", p, out);
                        break;
                    case HELMET:
                        float[] b = bounds(model, "helmet");
                        if (b != null) {
                            float e = ease(p);
                            float w = scale(0.55F + 0.45F * e);
                            out.put("helmet", transform(new Vector3f((b[0] + b[3]) / 2.0F, b[1], (b[2] + b[5]) / 2.0F), w, scale(e), w));
                        }
                }
            }
        }
    }

    private static void sleeve(BakedGeoModel model, String name, float p, Map<String, float[]> out) {
        if (!(p >= 1.0F)) {
            float[] b = bounds(model, name);
            if (b != null) {
                float e = ease(p);
                float w = scale(0.45F + 0.55F * e);
                out.put(name, transform(new Vector3f((b[0] + b[3]) / 2.0F, b[4], (b[2] + b[5]) / 2.0F), w, scale(e), w));
            }
        }
    }

    private static float[] transform(Vector3f at, float sx, float sy, float sz) {
        return new float[]{at.x, at.y, at.z, sx, sy, sz};
    }

    private static float ease(float p) {
        float q = 1.0F - p;
        return 1.0F - q * q * q;
    }

    private static float scale(float s) {
        return Math.max(0.02F, s);
    }

    @Nullable
    private static float[] bounds(BakedGeoModel model, String name) {
        GeoBone bone = model.getBone(name).orElse(null);
        if (bone != null && !bone.getCubes().isEmpty()) {
            float[] b = new float[]{Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};

            for (GeoCube cube : bone.getCubes()) {
                for (GeoQuad quad : cube.quads()) {
                    if (quad != null) {
                        for (GeoVertex vertex : quad.vertices()) {
                            Vector3f v = vertex.position();
                            b[0] = Math.min(b[0], v.x);
                            b[1] = Math.min(b[1], v.y);
                            b[2] = Math.min(b[2], v.z);
                            b[3] = Math.max(b[3], v.x);
                            b[4] = Math.max(b[4], v.y);
                            b[5] = Math.max(b[5], v.z);
                        }
                    }
                }
            }

            return b[0] <= b[3] ? b : null;
        } else {
            return null;
        }
    }

    private static final class Track {
        Item item;
        int visible;
        int retracting;
        float seen;
        final float[] formed = new float[NanoFormation.PARTS.length];
        final float[] retract = new float[NanoFormation.PARTS.length];

        Track(Item item) {
            this.item = item;
            Arrays.fill(this.formed, Float.NaN);
            Arrays.fill(this.retract, Float.NaN);
        }
    }
}
