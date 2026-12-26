package com.starksolution.gametest;

import static com.starksolution.gametest.TestSuits.check;

import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilityManager;
import com.starksolution.ability.AbilityToggles;
import com.starksolution.ability.ActionPose;
import com.starksolution.ability.ArmAim;
import com.starksolution.ability.ModAbilities;
import com.starksolution.ability.impl.RepulsorAbility;
import com.starksolution.config.CommonConfig;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.energy.SuitEnergy;
import com.starksolution.entity.RepulsorBlastEntity;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.entity.ai.ShellAttacks;
import com.starksolution.flight.BodyLean;
import com.starksolution.flight.FlightModel;
import com.starksolution.flight.Jet;
import com.starksolution.flight.Thrusters;
import com.starksolution.recall.SuitPiece;
import com.starksolution.suit.SuitCapabilities;
import com.starksolution.suit.SuitPoints;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.joml.Vector3f;

@GameTestHolder("starkarmory")
@PrefixGameTestTemplate(false)
public final class RepulsorTests {
    private static ServerPlayer shooter(GameTestHelper helper) {
        ServerPlayer player = TestSuits.player(helper);
        player.setPos(helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)));
        TestSuits.wear(player, TestSuits.suit("mark_3"), SuitPiece.BODY.toArray(new SuitPiece[0]));
        return player;
    }

    private static void key(ServerPlayer player, boolean down) {
        ResourceLocation id = ModAbilities.REPULSOR.get().id();
        AbilityManager.onInput(player, id, down, AbilityContext.NO_TARGETS);
    }

    private static int energy(ServerPlayer player) {
        return SuitEnergy.get(player.getItemBySlot(EquipmentSlot.CHEST));
    }

    private static int shots(ServerPlayer player) {
        return player.level().getEntitiesOfClass(RepulsorBlastEntity.class, player.getBoundingBox().inflate(4.0)).size();
    }

    /** Letting go without a click: no shot, no energy spent, and a later click does nothing. */
    @GameTest(template = "empty")
    public static void releasingCancels(GameTestHelper helper) {
        ServerPlayer player = shooter(helper);
        int before = energy(player);
        key(player, true);
        helper.runAfterDelay(15, () -> {
            key(player, false);
            check(shots(player) == 0, "fired on release");
            check(energy(player) == before, "energy spent on release");
            check(!AbilityManager.fireAimed(player), "fired without aiming");
            player.discard();
            helper.succeed();
        });
    }

    private static int fullCharge() {
        return CommonConfig.REPULSOR_CHARGE_TICKS.get();
    }

    /** The palm the newest shot left from: true for the left one. */
    private static boolean firedLeft(ServerPlayer player, Set<Integer> known) {
        for (RepulsorBlastEntity blast : player.level().getEntitiesOfClass(RepulsorBlastEntity.class, player.getBoundingBox().inflate(4.0))) {
            if (known.add(blast.getId())) {
                Vec3 from = blast.position();
                return from.distanceTo(ArmAim.palm(player, 1.0F, true)) < from.distanceTo(ArmAim.palm(player, 1.0F, false));
            }
        }

        throw new GameTestAssertException("no new blast");
    }

    /** The hands fire in turn, and each one gathers its own charge: the left is still full after the right has fired. */
    @GameTest(template = "empty")
    public static void handsTakeTurns(GameTestHelper helper) {
        ServerPlayer player = shooter(helper);
        RepulsorAbility repulsor = (RepulsorAbility)ModAbilities.REPULSOR.get();
        Set<Integer> known = new HashSet<>();
        check(fullCharge() < 24, "a full charge still takes " + fullCharge() + " ticks");
        int before = energy(player);
        key(player, true);
        helper.runAfterDelay(30, () -> {
            check(AbilityManager.fireAimed(player), "click did not fire");
            check(shots(player) == 1, "expected one blast, not " + shots(player));
            check(!firedLeft(player, known), "the first shot is for the right hand");
            int first = before - energy(player);
            check(first == repulsor.energyCost(1.0F), "full shot cost " + first);
            check(!AbilityManager.fireAimed(player), "no pause between shots");
            helper.runAfterDelay(6, () -> {
                int middle = energy(player);
                check(AbilityManager.fireAimed(player), "the arms did not stay in aim");
                check(firedLeft(player, known), "the second shot is for the left hand");
                check(middle - energy(player) == first, "the left hand lost its charge: " + (middle - energy(player)));
                helper.runAfterDelay(6, () -> {
                    int last = energy(player);
                    check(AbilityManager.fireAimed(player), "no third shot");
                    check(!firedLeft(player, known), "the third shot is for the right hand again");
                    int third = last - energy(player);
                    check(third == repulsor.energyCost(12.0F / fullCharge()), "the right hand has charged for 12 ticks, paid " + third);
                    player.discard();
                    helper.succeed();
                });
            });
        });
    }

    /** Anything in either hand keeps the repulsors shut, and picking something up while aiming calls the aim off. */
    @GameTest(template = "empty")
    public static void bothHandsMustBeFree(GameTestHelper helper) {
        ServerPlayer player = shooter(helper);
        StarkPlayerData data = StarkPlayerData.get(player).orElseThrow();
        for (InteractionHand hand : InteractionHand.values()) {
            player.setItemInHand(hand, new ItemStack(Items.STICK));
            key(player, true);
            check(data.abilities().charging() == null, "aims with something in " + hand);
            key(player, false);
            player.setItemInHand(hand, ItemStack.EMPTY);
        }

        key(player, true);
        check(data.abilities().charging() != null, "does not aim with free hands");
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH));
        check(!AbilityManager.fireAimed(player), "fires with a torch in the left hand");
        AbilityManager.tick(player, data);
        check(data.abilities().charging() == null, "still aims with a torch in the left hand");
        player.discard();
        helper.succeed();
    }

    /** One armored arm, or the left one behind the shield: the other hand fires alone and has to charge again every time. */
    @GameTest(template = "empty")
    public static void aLoneHandFiresByItself(GameTestHelper helper) {
        ServerPlayer lone = TestSuits.player(helper);
        lone.setPos(helper.absoluteVec(new Vec3(1.5, 1.0, 1.5)));
        TestSuits.wear(lone, TestSuits.suit("mark_3"), SuitPiece.CHEST, SuitPiece.LEFT_ARM);
        ServerPlayer shielded = shooter(helper);
        AbilityToggles.set(shielded.getItemBySlot(EquipmentSlot.CHEST), ModAbilities.NANO_SHIELD.get(), true);
        Set<Integer> known = new HashSet<>();
        key(lone, true);
        key(shielded, true);
        helper.runAfterDelay(20, () -> {
            check(AbilityManager.fireAimed(lone), "one arm does not fire");
            check(firedLeft(lone, known), "only the left arm is armored");
            known.clear();
            lone.level().getEntitiesOfClass(RepulsorBlastEntity.class, lone.getBoundingBox().inflate(8.0)).forEach(RepulsorBlastEntity::discard);
            check(AbilityManager.fireAimed(shielded), "no shot next to the shield");
            check(!firedLeft(shielded, known), "fired with the hand of the shield");
            helper.runAfterDelay(6, () -> {
                check(AbilityManager.fireAimed(lone), "no second shot");
                check(firedLeft(lone, known), "fired with a bare hand");
                known.addAll(shielded.level().getEntitiesOfClass(RepulsorBlastEntity.class, shielded.getBoundingBox().inflate(8.0)).stream().map(b -> b.getId()).toList());
                check(AbilityManager.fireAimed(shielded), "no second shot next to the shield");
                check(!firedLeft(shielded, known), "the second shot came from the hand of the shield");
                lone.discard();
                shielded.discard();
                helper.succeed();
            });
        });
    }

    /** The hands that aim do not push: flying is slower with them up, normal or in a boost, and back to full speed after. */
    @GameTest(template = "empty")
    public static void aimingSlowsTheFlight(GameTestHelper helper) {
        ServerPlayer player = shooter(helper);
        SuitCapabilities caps = SuitCapabilities.of(player);
        float share = CommonConfig.REPULSOR_FLIGHT_SPEED.get().floatValue();
        check(share < 1.0F, "no price for aiming");
        float cruise = FlightModel.speed(player, caps);
        float boost = FlightModel.boostSpeed(player, caps, false);
        key(player, true);
        TestSuits.near(cruise * share, FlightModel.speed(player, caps), "speed while aiming");
        TestSuits.near(boost * share, FlightModel.boostSpeed(player, caps, false), "boost while aiming");
        key(player, false);
        TestSuits.near(cruise, FlightModel.speed(player, caps), "speed after aiming");
        player.discard();
        helper.succeed();
    }

    /** No fire where the hands are not: an arm that is up for a weapon has no jet, the others keep theirs. */
    @GameTest(template = "empty")
    public static void busyArmsHaveNoFire(GameTestHelper helper) {
        for (ActionPose pose : ActionPose.values()) {
            boolean left = switch (pose) {
                case REPULSOR_LEFT, REPULSORS, TWIN, RAM, LASER, CLAMP, CANNON, UNIBEAM -> true;
                default -> false;
            };
            boolean right = switch (pose) {
                case REPULSOR_RIGHT, REPULSORS, TWIN, RAM, CANNON, UNIBEAM, HAMMER -> true;
                default -> false;
            };
            check(pose.takes(true) == left && pose.takes(false) == right, pose + " takes left " + pose.takes(true) + ", right " + pose.takes(false));
            Thrusters burning = Thrusters.ALL.freeing(pose.takes(true), pose.takes(false));
            SuitPoints points = SuitPoints.of(TestSuits.suit("mark_3"));
            int hands = 0;
            for (Jet jet : Jet.of(points, burning, false, 1.0F, 0.0F)) {
                if (jet.nozzle() == Jet.Nozzle.HAND) {
                    hands++;
                    check(jet.at().x > 0.0 ? !left : !right, pose + ": fire at a hand that is not there");
                }
            }

            check(hands == (left ? 0 : 1) + (right ? 0 : 1) && burning.leftFoot() && burning.rightFoot() && burning.back(), pose + " leaves " + burning);
        }

        helper.succeed();
    }

    /** Suits that fight by themselves use both hands too, one after the other. */
    @GameTest(template = "empty")
    public static void suitsOnTheirOwnTakeTurnsToo(GameTestHelper helper) {
        ServerPlayer owner = TestSuits.player(helper);
        Vec3 at = helper.absoluteVec(new Vec3(2.5, 1.0, 2.5));
        SuitShellEntity shell = SuitShellEntity.create(
            helper.getLevel(), TestSuits.suit("mark_3"), TestSuits.items(TestSuits.suit("mark_3")), at, 0.0F, null, owner.getUUID()
        );
        helper.getLevel().addFreshEntity(shell);
        Set<Integer> known = new HashSet<>();
        double[] side = new double[3];
        for (int i = 0; i < 3; i++) {
            check(ShellAttacks.repulsorAt(helper.getLevel(), shell, at.add(0.0, 1.0, 20.0), 0.5F), "no shot " + i);
            for (RepulsorBlastEntity blast : helper.getLevel().getEntitiesOfClass(RepulsorBlastEntity.class, shell.getBoundingBox().inflate(3.0))) {
                if (known.add(blast.getId())) {
                    side[i] = blast.getX() - at.x;
                }
            }
        }

        check(side[0] * side[1] < 0.0 && Math.abs(side[0] - side[2]) < 0.01, "shots left from " + java.util.Arrays.toString(side));
        shell.discard();
        owner.discard();
        helper.succeed();
    }

    /** Standing, crouching and leaning in flight: the arm points along the sight and the shot crosses the crosshair. */
    @GameTest(template = "empty")
    public static void palmFollowsTheBody(GameTestHelper helper) {
        ServerPlayer player = shooter(helper);
        player.setPos(player.getX(), player.getY() + 60.0, player.getZ());
        BodyLean[] leans = {BodyLean.NONE, new BodyLean(90.0F, 0.0F), new BodyLean(60.0F, 35.0F), new BodyLean(150.0F, -20.0F)};
        for (BodyLean lean : leans) {
            for (float pitch : new float[]{-89.0F, -40.0F, 0.0F, 35.0F, 89.0F}) {
                for (float yaw : new float[]{0.0F, 77.0F, -160.0F}) {
                    player.setYRot(yaw);
                    player.setYHeadRot(yaw);
                    player.setXRot(pitch);
                    StarkPlayerData.get(player).orElseThrow().setLean(lean);
                    String where = lean + " pitch " + pitch + " yaw " + yaw;
                    Vector3f arm = ArmAim.pose(player, 1.0F).transform(new Vector3f(0.0F, 1.0F, 0.0F));
                    arm.rotateZ((float)Math.PI);
                    arm.rotateY((float)Math.toRadians(180.0F - yaw));
                    arm.rotateY((float)Math.toRadians(yaw)).rotateX((float)Math.toRadians(lean.tilt()));
                    arm.rotateZ((float)Math.toRadians(lean.roll())).rotateY((float)Math.toRadians(-yaw));
                    check(arm.distance(player.getLookAngle().toVector3f()) < 0.01F, "arm off the sight: " + where);
                    ArmAim.Shot shot = ArmAim.shot(player, false, 64.0);
                    Vec3 aim = ArmAim.crosshair(player, 64.0);
                    Vec3 end = shot.from().add(shot.direction().scale(shot.from().distanceTo(aim)));
                    check(end.distanceTo(aim) < 0.05, "shot misses the crosshair by " + end.distanceTo(aim) + ": " + where);
                    check(shot.from().distanceTo(player.getEyePosition()) < 2.2, "palm too far: " + where);
                }
            }
        }

        StarkPlayerData.get(player).orElseThrow().setLean(BodyLean.NONE);
        player.setXRot(0.0F);
        double standing = ArmAim.palm(player, 1.0F, false).y;
        player.setPose(Pose.CROUCHING);
        double crouched = ArmAim.palm(player, 1.0F, false).y;
        check(standing - crouched > 0.2 && standing - crouched < 0.4, "crouching lowers the palm by " + (standing - crouched));
        player.discard();
        helper.succeed();
    }

    /** A wall between the eyes and the hand: the shot must not start behind it. */
    @GameTest(template = "empty")
    public static void palmDoesNotShootThroughWalls(GameTestHelper helper) {
        ServerPlayer player = shooter(helper);
        player.setPos(helper.absoluteVec(new Vec3(2.5, 1.0, 2.7)));
        player.setYRot(0.0F);
        player.setXRot(0.0F);
        for (int x = 1; x <= 3; x++) {
            for (int y = 1; y <= 3; y++) {
                helper.setBlock(x, y, 3, Blocks.STONE);
            }
        }

        Vec3 from = ArmAim.shot(player, false, 64.0).from();
        check(from.z < helper.absoluteVec(new Vec3(0.0, 0.0, 3.0)).z, "shot starts inside the wall");
        player.discard();
        helper.succeed();
    }
}
