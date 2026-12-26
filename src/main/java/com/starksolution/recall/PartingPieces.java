package com.starksolution.recall;

import com.starksolution.entity.SuitPieceEntity;
import com.starksolution.suit.SuitDefinition;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Only for the eye: the suit leaving a fallen wearer. The real pieces are already safe when this starts. */
public final class PartingPieces extends Delivery {
    private static final int LIFE = 50;
    private final List<SuitPieceEntity> flying = new ArrayList<>();

    public PartingPieces(ServerLevel level, LivingEntity wearer, SuitDefinition suit, List<EquipmentSlot> slots, @Nullable GlobalPos home) {
        super(level, null);
        Vec3 goal = home == null ? wearer.position().add(0.0, 48.0, 0.0) : CaseReturn.offTowards(level, home, wearer.position(), 48.0);
        for (SuitPiece piece : SuitPiece.BODY) {
            if (slots.stream().anyMatch(piece::covers)) {
                Vec3 from = piece.anchor(wearer);
                SuitPieceEntity entity = SuitPieceEntity.create(level, suit, piece, from, new Vec3(0.0, 0.45, 0.0), wearer.yBodyRot)
                    .people(wearer.getUUID(), wearer.getUUID());
                entity.plan(goal, wearer.yBodyRot, false);
                level.addFreshEntity(entity);
                this.flying.add(entity);
            }
        }
    }

    @Override
    protected void update() {
        if (this.age >= LIFE) {
            this.finishNow();
        }
    }

    @Override
    public void finishNow() {
        this.flying.forEach(Entity::discard);
        this.finish();
    }

    @Override
    public boolean involves(Entity entity) {
        return false;
    }
}
