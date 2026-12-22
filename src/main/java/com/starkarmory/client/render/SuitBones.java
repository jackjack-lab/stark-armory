package com.starkarmory.client.render;

import org.jetbrains.annotations.Nullable;
import com.starkarmory.recall.SuitAssembly;
import com.starkarmory.recall.SuitPiece;
import com.starkarmory.suit.ModelAttachment;
import com.starkarmory.suit.SuitDefinition;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.function.Consumer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.state.BoneSnapshot;

public final class SuitBones {
    private static final Map<SuitPiece, List<String>> PIECE_BONES = new EnumMap<>(SuitPiece.class);

    private SuitBones() {
    }

    /** The piece whose outermost bone this is. */
    @Nullable
    public static SuitPiece pieceOf(String bone) {
        for (Entry<SuitPiece, List<String>> e : PIECE_BONES.entrySet()) {
            if (e.getValue().contains(bone)) {
                return e.getKey();
            }
        }

        return null;
    }

    public static void resetBelowRoots(BakedGeoModel model) {
        for (GeoBone root : model.topLevelBones()) {
            for (GeoBone child : root.getChildBones()) {
                showTree(child);
            }
        }
    }

    public static void hideMissing(BakedGeoModel model, ItemStack stack, EquipmentSlot slot) {
        int mask = SuitAssembly.visibleMask(stack, slot);
        if (mask != SuitPiece.withGloves(SuitPiece.fullMask(slot))) {
            switch (slot) {
                case CHEST:
                    if (!has(mask, SuitPiece.CHEST)) {
                        bone(model, "chest", b -> b.setHidden(true));
                    }

                    arm(model, mask, SuitPiece.RIGHT_ARM, SuitPiece.RIGHT_GLOVE, "right_arm", "right_hand");
                    arm(model, mask, SuitPiece.LEFT_ARM, SuitPiece.LEFT_GLOVE, "left_arm", "left_hand");
                    break;
                case LEGS:
                    if (!has(mask, SuitPiece.RIGHT_LEG)) {
                        bone(model, "right_leg", b -> b.setHidden(true));
                    }

                    if (!has(mask, SuitPiece.LEFT_LEG)) {
                        bone(model, "left_leg", b -> b.setHidden(true));
                    }
                    break;
                case FEET:
                    if (!has(mask, SuitPiece.RIGHT_BOOT)) {
                        bone(model, "right_boot", b -> b.setHidden(true));
                    }

                    if (!has(mask, SuitPiece.LEFT_BOOT)) {
                        bone(model, "left_boot", b -> b.setHidden(true));
                    }
                    break;
                case HEAD:
                    if (!has(mask, SuitPiece.HELMET)) {
                        bone(model, "helmet", b -> b.setHidden(true));
                    }
            }
        }
    }

    private static void arm(BakedGeoModel model, int mask, SuitPiece arm, SuitPiece glove, String armBone, String handBone) {
        boolean hasGlove = has(mask, glove);
        if (!has(mask, arm)) {
            bone(model, armBone, b -> {
                b.setHidden(true);
                if (hasGlove) {
                    b.setChildrenHidden(false);
                }
            });
            if (arm == SuitPiece.RIGHT_ARM) {
                bone(model, "minigun", b -> b.setHidden(true));
            }
        }

        if (!hasGlove) {
            bone(model, handBone, b -> b.setHidden(true));
        }
    }

    private static boolean has(int mask, SuitPiece piece) {
        return (mask & piece.bit()) != 0;
    }

    public static void showAll(BakedGeoModel model) {
        for (GeoBone root : model.topLevelBones()) {
            resetPoseTree(root);
            showTree(root);
        }
    }

    public static void showOnly(BakedGeoModel model, SuitPiece piece) {
        Set<String> wanted = Set.copyOf(PIECE_BONES.get(piece));

        for (GeoBone root : model.topLevelBones()) {
            resetPoseTree(root);
            visit(root, wanted, piece);
        }
    }

    private static boolean visit(GeoBone bone, Set<String> wanted, SuitPiece piece) {
        if (wanted.contains(bone.getName())) {
            showPart(bone, piece);
            return true;
        }

        boolean anyShown = false;

        for (GeoBone child : bone.getChildBones()) {
            anyShown |= visit(child, wanted, piece);
        }

        bone.setHidden(true);
        if (anyShown) {
            bone.setChildrenHidden(false);
        }

        return anyShown;
    }

    private static void showPart(GeoBone bone, SuitPiece piece) {
        if (isOtherPart(bone.getName(), piece)) {
            bone.setHidden(true);
        } else {
            bone.setHidden(false);

            for (GeoBone child : bone.getChildBones()) {
                showPart(child, piece);
            }
        }
    }

    private static boolean isOtherPart(String name, SuitPiece piece) {
        for (Entry<SuitPiece, List<String>> e : PIECE_BONES.entrySet()) {
            if (e.getKey() != piece && !piece.carries(e.getKey()) && e.getValue().contains(name)) {
                return true;
            }
        }

        return false;
    }

    public static void reactorOnly(BakedGeoModel model) {
        resetBelowRoots(model);
        bone(model, "chest", chest -> {
            chest.setHidden(true);
            chest.setChildrenHidden(false);

            for (GeoBone child : chest.getChildBones()) {
                if (!child.getName().equals("reactor")) {
                    child.setHidden(true);
                }
            }
        });
        bone(model, "right_arm", b -> b.setHidden(true));
        bone(model, "left_arm", b -> b.setHidden(true));
    }

    public static void applyAttachments(BakedGeoModel model, SuitDefinition suit) {
        Set<ModelAttachment> enabled = suit.attachments();

        for (ModelAttachment attachment : ModelAttachment.values()) {
            if (!enabled.contains(attachment)) {
                bone(model, attachment.boneName(), b -> b.setHidden(true));
            }
        }
    }

    private static void showTree(GeoBone bone) {
        bone.setHidden(false);

        for (GeoBone child : bone.getChildBones()) {
            showTree(child);
        }
    }

    private static void resetPoseTree(GeoBone bone) {
        BoneSnapshot rest = bone.getInitialSnapshot();
        bone.setRotX(rest.getRotX());
        bone.setRotY(rest.getRotY());
        bone.setRotZ(rest.getRotZ());
        bone.setPosX(rest.getOffsetX());
        bone.setPosY(rest.getOffsetY());
        bone.setPosZ(rest.getOffsetZ());
        bone.setScaleX(rest.getScaleX());
        bone.setScaleY(rest.getScaleY());
        bone.setScaleZ(rest.getScaleZ());

        for (GeoBone child : bone.getChildBones()) {
            resetPoseTree(child);
        }
    }

    private static void bone(BakedGeoModel model, String name, Consumer<GeoBone> action) {
        model.getBone(name).ifPresent(action);
    }

    static {
        PIECE_BONES.put(SuitPiece.HELMET, List.of("helmet"));
        PIECE_BONES.put(SuitPiece.CHEST, List.of("chest"));
        PIECE_BONES.put(SuitPiece.LEFT_ARM, List.of("left_arm"));
        PIECE_BONES.put(SuitPiece.RIGHT_ARM, List.of("right_arm"));
        PIECE_BONES.put(SuitPiece.LEFT_GLOVE, List.of("left_hand"));
        PIECE_BONES.put(SuitPiece.RIGHT_GLOVE, List.of("right_hand"));
        PIECE_BONES.put(SuitPiece.LEFT_LEG, List.of("left_leg"));
        PIECE_BONES.put(SuitPiece.LEFT_BOOT, List.of("left_boot"));
        PIECE_BONES.put(SuitPiece.RIGHT_BOOT, List.of("right_boot"));
        PIECE_BONES.put(SuitPiece.RIGHT_LEG, List.of("right_leg"));
    }
}
