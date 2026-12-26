package com.starksolution.client.render.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starksolution.StarkSolution;
import com.starksolution.client.render.SuitBones;
import com.starksolution.suit.SuitDefinition;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.Mth;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.util.RenderUtils;

/**
 * How a suit stands in a case: measured on the model itself, vertex by vertex, then centred, made smaller if it must be,
 * and at last with the arms drawn closer to the body. All sizes in pixels, sixteen to a block.
 */
public record SuitFit(float scale, float armShift, Vector3f offset, Vector3f size) {
    public static final float MIN_SCALE = 0.85F;
    private static final float MAX_ARM_SHIFT = 2.2F;
    private static final Map<String, SuitFit> CACHE = new HashMap<>();

    /** Room between floor and ceiling, glass and glass, front and back. */
    public enum Room {
        /** One scale for all: side by side, the heads must be the same size and at the same height. */
        SLIM(15.6F, 29.8F, 13.8F, MIN_SCALE),
        BIG(43.0F, 44.0F, 42.0F, 1.5F),
        /** Nothing around: as large as on a player, whom the game draws at fifteen sixteenths. */
        OPEN(1000.0F, 1000.0F, 1000.0F, 0.9375F);

        final float width;
        final float height;
        final float depth;
        final float maxScale;

        Room(float width, float height, float depth, float maxScale) {
            this.width = width;
            this.height = height;
            this.depth = depth;
            this.maxScale = maxScale;
        }
    }

    public static void clear() {
        CACHE.clear();
    }

    @Nullable
    public static SuitFit of(SuitDefinition suit, Room room) {
        return CACHE.computeIfAbsent(suit.id() + room, key -> measure(suit, room));
    }

    @Nullable
    private static SuitFit measure(SuitDefinition suit, Room room) {
        BakedGeoModel model = GeckoLibCache.getBakedModels().get(StarkSolution.id("geo/armor/" + suit.id() + ".geo.json"));
        if (model == null) {
            return null;
        }

        SuitBones.resetBelowRoots(model);
        Vector3f low = new Vector3f(Float.MAX_VALUE);
        Vector3f high = new Vector3f(-Float.MAX_VALUE);
        for (GeoBone root : model.topLevelBones()) {
            // The first bones carry whatever pose was drawn last: in a case they are straight.
            for (GeoCube cube : root.getCubes()) {
                add(new PoseStack(), cube, low, high);
            }

            for (GeoBone child : root.getChildBones()) {
                add(new PoseStack(), child, low, high);
            }
        }

        Vector3f size = new Vector3f(high).sub(low).mul(16.0F);
        float scale = Math.min(room.maxScale, Math.min(room.height / size.y, room.depth / size.z));
        scale = Math.max(MIN_SCALE, Math.min(scale, Math.max(MIN_SCALE, room.width / size.x)));
        float shift = Mth.clamp((size.x - room.width / scale) / 2.0F, 0.0F, MAX_ARM_SHIFT);
        Vector3f offset = new Vector3f(-(low.x + high.x) / 2.0F, -low.y, -(low.z + high.z) / 2.0F).mul(16.0F);
        return new SuitFit(scale, shift, offset, size);
    }

    private static void add(PoseStack pose, GeoBone bone, Vector3f low, Vector3f high) {
        pose.pushPose();
        RenderUtils.prepMatrixForBone(pose, bone);
        for (GeoCube cube : bone.getCubes()) {
            add(pose, cube, low, high);
        }

        for (GeoBone child : bone.getChildBones()) {
            add(pose, child, low, high);
        }

        pose.popPose();
    }

    private static void add(PoseStack pose, GeoCube cube, Vector3f low, Vector3f high) {
        pose.pushPose();
        RenderUtils.translateToPivotPoint(pose, cube);
        RenderUtils.rotateMatrixAroundCube(pose, cube);
        RenderUtils.translateAwayFromPivotPoint(pose, cube);
        for (GeoQuad quad : cube.quads()) {
            if (quad != null) {
                for (GeoVertex vertex : quad.vertices()) {
                    Vector4f at = pose.last().pose().transform(new Vector4f(vertex.position(), 1.0F));
                    low.min(new Vector3f(at.x, at.y, at.z));
                    high.max(new Vector3f(at.x, at.y, at.z));
                }
            }
        }

        pose.popPose();
    }

    /** What the suit takes up once it is in the case. */
    public Vector3f shown() {
        return new Vector3f(this.size.x - 2.0F * this.armShift, this.size.y, this.size.z).mul(this.scale);
    }

    /** Blocks from the middle of a carousel at which it stays in its own sixth, however the plate turns. */
    public double spacing() {
        Vector3f shown = this.shown();
        return (shown.z / 2.0F + shown.x / 2.0F / 0.57735F) / 16.0F;
    }

    public boolean fits(Room room) {
        Vector3f shown = this.shown();
        return this.scale >= MIN_SCALE && shown.x <= room.width + 0.05F && shown.y <= room.height + 0.05F && shown.z <= room.depth + 0.05F;
    }
}
