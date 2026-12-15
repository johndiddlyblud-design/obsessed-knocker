package com.knocker;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class KnockerEntity extends PathAwareEntity implements GeoEntity {
    private static final TrackedData<Integer> VARIANT = DataTracker.registerData(KnockerEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Boolean> SITTING = DataTracker.registerData(KnockerEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<String> ANIM = DataTracker.registerData(KnockerEntity.class, TrackedDataHandlerRegistry.STRING);
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.knocker.walk");
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.knocker.idle");
    private static final RawAnimation SIT = RawAnimation.begin().thenLoop("animation.knoker-poses-sit");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    public long sitUntil;
    public long guardianUntil;
    public BlockPos lyingBed;
    private boolean locked;

    public KnockerEntity(EntityType<? extends KnockerEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder attributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 200)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.24)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 6);
    }

    public static boolean canSpawn(EntityType<KnockerEntity> type, ServerWorldAccess world, SpawnReason reason, BlockPos pos, Random random) {
        if (world.toServerWorld().getTime() < 48000 || !world.isSkyVisible(pos)) return false;
        if (world.getLightLevel(pos) > 7 && random.nextInt(7) != 0) return false;
        return Knockers.any(world.toServerWorld().getServer()) == null;
    }

    @Override
    protected void initGoals() {
        goalSelector.add(0, new SwimGoal(this));
        goalSelector.add(2, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.add(5, new ObsessedFollowGoal(this));
        targetSelector.add(1, new ActiveTargetGoal<>(this, HostileEntity.class, 5, false, false, e -> guardianUntil > Scheduler.now && !(e instanceof KnockerEntity) && e.squaredDistanceTo(this) < 256));
        goalSelector.add(9, new LookAtEntityGoal(this, PlayerEntity.class, 48, 0.006f));
        goalSelector.add(12, new WanderAroundFarGoal(this, 1.1));
        goalSelector.add(13, new LookAroundGoal(this));
    }

    @Override
    protected void initDataTracker() {
        super.initDataTracker();
        dataTracker.startTracking(VARIANT, 0);
        dataTracker.startTracking(SITTING, false);
        dataTracker.startTracking(ANIM, "");
    }

    public int getVariant() {
        return dataTracker.get(VARIANT);
    }

    public void setVariant(int v) {
        dataTracker.set(VARIANT, v);
    }

    public boolean isSitting() {
        return dataTracker.get(SITTING);
    }

    public void setSitting(boolean s) {
        dataTracker.set(SITTING, s);
        getNavigation().stop();
    }

    @Override
    public void tick() {
        super.tick();
        if (!getWorld().isClient && guardianUntil > 0 && guardianUntil <= Scheduler.now) {
            guardianUntil = 0;
            setTarget(null);
        }
    }

    @Override
    public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason reason, EntityData data, NbtCompound nbt) {
        EntityData result = super.initialize(world, difficulty, reason, data, nbt);
        world.playSound(null, getBlockPos(), ModSounds.SCARY_KNOCKER_SPAWN, SoundCategory.HOSTILE, 1f, 1f);
        return result;
    }

    public String getAnim() {
        return dataTracker.get(ANIM);
    }

    public void setAnim(String a) {
        dataTracker.set(ANIM, a);
    }

    public boolean isLocked() {
        return locked;
    }

    public void setLocked(boolean l) {
        locked = l;
        if (l) getNavigation().stop();
    }

    public boolean isBusy() {
        return isSitting() || locked || lyingBed != null;
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isBusy();
    }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (hand != Hand.MAIN_HAND) return ActionResult.PASS;
        if (player instanceof ServerPlayerEntity sp) Menus.open(sp, "m1");
        return ActionResult.success(getWorld().isClient);
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        if (lyingBed != null && !getWorld().isClient) BedSystem.wake(this);
        return super.damage(source, amount);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource s) {
        return s.isIn(DamageTypeTags.IS_FALL) || s.isIn(DamageTypeTags.IS_EXPLOSION) || s.isIn(DamageTypeTags.IS_PROJECTILE)
                || s.isIn(DamageTypeTags.IS_FIRE) || s.isIn(DamageTypeTags.IS_DROWNING) || super.isInvulnerableTo(s);
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("Variant", getVariant());
        nbt.putBoolean("Sitting", isSitting());
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        setVariant(nbt.getInt("Variant"));
        setSitting(nbt.getBoolean("Sitting"));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.SCARY_KNOCKER_BREATH;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.SCARY_KNOCKER_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.SCARY_KNOCKER_DEATH;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 4, state -> {
            String a = getAnim();
            if (!a.isEmpty()) return state.setAndContinue(RawAnimation.begin().thenPlayAndHold(a));
            if (isSitting()) return state.setAndContinue(SIT);
            return state.setAndContinue(state.isMoving() ? WALK : IDLE);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
