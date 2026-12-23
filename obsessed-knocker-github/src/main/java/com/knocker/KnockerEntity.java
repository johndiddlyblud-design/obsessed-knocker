package com.knocker;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.text.Text;
import software.bernie.geckolib.core.object.PlayState;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.ai.pathing.MobNavigation;
import net.minecraft.util.math.Vec3d;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.util.math.Direction;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolItem;
import net.minecraft.sound.SoundEvents;
import net.minecraft.entity.LivingEntity;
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
    private static final TrackedData<Integer> STATE = DataTracker.registerData(KnockerEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final RawAnimation CRAWL = RawAnimation.begin().thenLoop("animation.knocker.crawl");
    private static final RawAnimation SNEAK = RawAnimation.begin().thenLoop("animation.knocker.sneak");
    private static final RawAnimation SNEAK_WALK = RawAnimation.begin().thenLoop("animation.knocker.sneak_walk");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("animation.knocker.run");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.knocker.walk");
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.knocker.idle");
    private static final RawAnimation SIT = RawAnimation.begin().thenLoop("animation.knoker-poses-sit");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    public long sitUntil;
    public long guardianUntil;
    public long lastBreak;
    public BlockPos leanSpot;
    public Direction leanWall;
    public boolean leaning;
    public long leanUntil;
    public String mode = "";
    public long modeUntil;
    public long nextMode;
    public long stateUntil;
    public UUID modePlayer;
    public final List<ItemStack> stolen = new ArrayList<>();
    private int stateCache;
    private long leapCooldown;
    private long lastChase;
    private Vec3d chaseGoal;
    private final Map<BlockPos, Boolean> openedDoors = new HashMap<>();
    public BlockPos bedFoot;
    public String bedAnim = "";
    public Vec3d bedTowards;
    public long bedUntil;
    public LivingEntity mimicTarget;
    public long mimicUntil;
    public BlockPos mineTarget;
    public long mineGiveUp;
    public UUID mineOwner;
    public ItemStack tool = ItemStack.EMPTY;
    public ItemStack weapon = ItemStack.EMPTY;
    public final List<ItemStack> drops = new ArrayList<>();
    public BlockPos lyingBed;
    private boolean locked;

    public KnockerEntity(EntityType<? extends KnockerEntity> type, World world) {
        super(type, world);
        if (getNavigation() instanceof MobNavigation nav) nav.setCanPathThroughDoors(true);
        setCustomName(Text.literal("The Knocker"));
        setCustomNameVisible(true);
    }

    public static DefaultAttributeContainer.Builder attributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 200)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.24)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 2);
    }

    public static boolean canSpawn(EntityType<KnockerEntity> type, ServerWorldAccess world, SpawnReason reason, BlockPos pos, Random random) {
        if (world.toServerWorld().getTime() < 48000 || !world.isSkyVisible(pos)) return false;
        if (world.getLightLevel(pos) > 7 && random.nextInt(7) != 0) return false;
        return Knockers.any(world.toServerWorld().getServer()) == null;
    }

    @Override
    protected void initGoals() {
        goalSelector.add(0, new SwimGoal(this));
        goalSelector.add(1, new MimicAttackGoal(this));
        goalSelector.add(2, new GoToBedGoal(this));
        goalSelector.add(2, new MimicMineGoal(this));
        goalSelector.add(3, new BehaviorGoal(this));
        goalSelector.add(3, new LeanGoal(this));
        targetSelector.add(0, new RevengeGoal(this, PlayerEntity.class));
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
        dataTracker.startTracking(STATE, 0);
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
        if (getWorld().isClient) return;
        if (!hasCustomName()) {
            setCustomName(Text.literal("The Knocker"));
            setCustomNameVisible(true);
        }
        if (guardianUntil > 0 && guardianUntil <= Scheduler.now) {
            guardianUntil = 0;
            setTarget(null);
        }
        if (!mode.isEmpty() && Scheduler.now >= modeUntil) mode = "";
        leap();
        if (leaning) {
            setVelocity(Vec3d.ZERO);
            if (Scheduler.now >= leanUntil || getWorld().getClosestPlayer(this, 12) == null) stopLean();
        }
        doors();
        if (isSprinting() && Scheduler.now - lastChase > 4) setSprinting(false);
        if (stateCache != 0) {
            if (stateUntil > 0 && Scheduler.now >= stateUntil) {
                stateUntil = 0;
                setState(0);
            } else if (age % 10 == 0) {
                addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 20, 3, false, false));
            }
        }
    }

    @Override
    public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason reason, EntityData data, NbtCompound nbt) {
        EntityData result = super.initialize(world, difficulty, reason, data, nbt);
        world.playSound(null, getBlockPos(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.NEUTRAL, 1f, 1f);
        world.toServerWorld().getServer().getPlayerManager().broadcast(Text.translatable("multiplayer.player.joined", Text.literal("The Knocker")).formatted(net.minecraft.util.Formatting.YELLOW), false);
        return result;
    }

    public void holdTool() {
        equipStack(EquipmentSlot.MAINHAND, tool);
    }

    private static double damageOf(ItemStack s) {
        double d = 0;
        for (EntityAttributeModifier m : s.getAttributeModifiers(EquipmentSlot.MAINHAND).get(EntityAttributes.GENERIC_ATTACK_DAMAGE)) d += m.getValue();
        return d;
    }

    public void holdWeapon() {
        equipStack(EquipmentSlot.MAINHAND, damageOf(weapon) >= damageOf(tool) ? weapon : tool);
    }

    public ItemStack bestFor(BlockState s) {
        ItemStack best = ItemStack.EMPTY;
        float speed = 1f;
        for (ItemStack c : new ItemStack[]{tool, weapon}) {
            if (c.isEmpty() || (s.isToolRequired() && !c.isSuitableFor(s))) continue;
            float sp = c.getMiningSpeedMultiplier(s);
            if (sp > speed) {
                best = c;
                speed = sp;
            }
        }
        return best;
    }

    public void wearHeld() {
        ItemStack h = getMainHandStack();
        if (h.isEmpty() || !h.isDamageable() || !h.damage(1, getRandom(), null)) return;
        if (h == weapon) weapon = ItemStack.EMPTY;
        if (h == tool) tool = ItemStack.EMPTY;
        equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        playSound(SoundEvents.ENTITY_ITEM_BREAK, 1f, 1f);
    }

    @Override
    protected void dropEquipment(DamageSource source, int looting, boolean allowDrops) {
        super.dropEquipment(source, looting, allowDrops);
        if (!tool.isEmpty()) dropStack(tool);
        if (!weapon.isEmpty()) dropStack(weapon);
        drops.forEach(this::dropStack);
        stolen.forEach(this::dropStack);
    }

    public void chase(Vec3d goal, double speed, boolean sprint) {
        lastChase = Scheduler.now;
        chaseGoal = goal;
        setSprinting(sprint);
        boolean ok = getNavigation().startMovingTo(goal.x, goal.y, goal.z, speed);
        if (!ok || getNavigation().getCurrentPath() == null || !getNavigation().getCurrentPath().reachesTarget()) getMoveControl().moveTo(goal.x, goal.y, goal.z, speed);
    }

    private void doors() {
        if (age % 2 != 0) return;
        net.minecraft.world.World w = getWorld();
        Path path = getNavigation().getCurrentPath();
        if (path != null && !path.isFinished()) {
            int from = path.getCurrentNodeIndex();
            for (int i = from; i < Math.min(path.getLength(), from + 2); i++) {
                BlockPos n = path.getNode(i).getBlockPos();
                for (BlockPos b : new BlockPos[]{n, n.up()}) {
                    BlockState s = w.getBlockState(b);
                    if (!(s.getBlock() instanceof DoorBlock door) || s.isOf(Blocks.IRON_DOOR) || s.get(DoorBlock.OPEN) || squaredDistanceTo(Vec3d.ofCenter(b)) > 9) continue;
                    BlockPos low = s.get(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? b.down() : b;
                    door.setOpen(this, w, w.getBlockState(low), low, true);
                    openedDoors.put(low, false);
                }
            }
        }
        openedDoors.entrySet().removeIf(en -> {
            BlockPos b = en.getKey();
            BlockState s = w.getBlockState(b);
            if (!(s.getBlock() instanceof DoorBlock door)) return true;
            double d = squaredDistanceTo(Vec3d.ofCenter(b));
            if (d < 2.25) en.setValue(true);
            if (en.getValue() && d > 6.25) {
                door.setOpen(this, w, s, b, false);
                return true;
            }
            return false;
        });
    }

    private boolean solidBelow(double x, double z, int depth) {
        BlockPos b = BlockPos.ofFloored(x, getY(), z).down(depth);
        return !getWorld().getBlockState(b).getCollisionShape(getWorld(), b).isEmpty();
    }

    private boolean roomAt(double x, double z) {
        BlockPos b = BlockPos.ofFloored(x, getY(), z);
        return getWorld().getBlockState(b).getCollisionShape(getWorld(), b).isEmpty() && getWorld().getBlockState(b.up()).getCollisionShape(getWorld(), b.up()).isEmpty();
    }

    private void leap() {
        if (!isOnGround() || Scheduler.now < leapCooldown || chaseGoal == null || Scheduler.now - lastChase > 3) return;
        double dx = chaseGoal.x - getX();
        double dz = chaseGoal.z - getZ();
        double len = Math.hypot(dx, dz);
        if (len < 1.5) return;
        dx /= len;
        dz /= len;
        if (solidBelow(getX() + dx * 0.9, getZ() + dz * 0.9, 1) || solidBelow(getX() + dx * 0.9, getZ() + dz * 0.9, 2)) return;
        for (int d = 2; d <= 4; d++) {
            double x = getX() + dx * d;
            double z = getZ() + dz * d;
            if (roomAt(x, z) && (solidBelow(x, z, 1) || solidBelow(x, z, 2))) {
                leapCooldown = Scheduler.now + 20;
                double sp = Math.min(0.6, (d + 0.6) / 7.5);
                setVelocity(dx * sp, 0.42, dz * sp);
                return;
            }
        }
    }

    public void stopLean() {
        leaning = false;
        leanSpot = null;
        if (getAnim().equals("animation.knocker.lean")) setAnim("");
    }

    public int getState() {
        return dataTracker.get(STATE);
    }

    public void setState(int s) {
        stateCache = s;
        dataTracker.set(STATE, s);
        calculateDimensions();
    }

    @Override
    public void onTrackedDataSet(TrackedData<?> data) {
        super.onTrackedDataSet(data);
        if (data == STATE) {
            stateCache = dataTracker.get(STATE);
            calculateDimensions();
        }
    }

    @Override
    public EntityDimensions getDimensions(EntityPose pose) {
        return stateCache == 0 ? super.getDimensions(pose) : EntityDimensions.fixed(0.6f, 0.8f);
    }

    public void attackSwing() {
        swingHand(Hand.MAIN_HAND);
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
        return isSitting() || locked || lyingBed != null || leaning;
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isBusy();
    }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (hand != Hand.MAIN_HAND) return ActionResult.PASS;
        ItemStack held = player.getStackInHand(hand);
        boolean take = held.isEmpty() && player.isSneaking();
        if (!take && !(held.getItem() instanceof ToolItem) && !(held.getItem() instanceof ArmorItem)) {
            if (player instanceof ServerPlayerEntity sp) Menus.open(sp, "m1");
            return ActionResult.success(getWorld().isClient);
        }
        if (getWorld().isClient) return ActionResult.SUCCESS;
        if (take) {
            for (ItemStack s : new ItemStack[]{tool, weapon}) if (!s.isEmpty()) player.getInventory().offerOrDrop(s);
            tool = ItemStack.EMPTY;
            weapon = ItemStack.EMPTY;
            equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack a = getEquippedStack(slot);
                if (a.isEmpty()) continue;
                player.getInventory().offerOrDrop(a);
                equipStack(slot, ItemStack.EMPTY);
            }
        } else {
            ItemStack one = held.copy();
            one.setCount(1);
            if (!player.getAbilities().creativeMode) held.decrement(1);
            if (one.getItem() instanceof ArmorItem armor) {
                EquipmentSlot slot = armor.getType().getEquipmentSlot();
                ItemStack old = getEquippedStack(slot);
                if (!old.isEmpty()) player.getInventory().offerOrDrop(old);
                equipStack(slot, one);
                setEquipmentDropChance(slot, 1f);
            } else {
                boolean sword = one.getItem() instanceof SwordItem;
                boolean axe = one.getItem() instanceof AxeItem;
                boolean toWeapon = sword || (axe && (weapon.isEmpty() || weapon.getItem() instanceof AxeItem || !(tool.isEmpty() || tool.getItem() instanceof AxeItem)));
                ItemStack old = toWeapon ? weapon : tool;
                if (toWeapon) weapon = one;
                else tool = one;
                if (!old.isEmpty()) player.getInventory().offerOrDrop(old);
                equipStack(EquipmentSlot.MAINHAND, one);
            }
        }
        playSound(SoundEvents.ITEM_ARMOR_EQUIP_IRON, 1f, 1f);
        return ActionResult.SUCCESS;
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        if (lyingBed != null && !getWorld().isClient) BedSystem.wake(this);
        if (leaning) stopLean();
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
        nbt.put("KTool", tool.writeNbt(new NbtCompound()));
        nbt.put("KWeapon", weapon.writeNbt(new NbtCompound()));
        net.minecraft.nbt.NbtList st = new net.minecraft.nbt.NbtList();
        stolen.forEach(s -> st.add(s.writeNbt(new NbtCompound())));
        nbt.put("KStolen", st);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        setVariant(nbt.getInt("Variant"));
        setSitting(nbt.getBoolean("Sitting"));
        tool = ItemStack.fromNbt(nbt.getCompound("KTool"));
        weapon = ItemStack.fromNbt(nbt.getCompound("KWeapon"));
        net.minecraft.nbt.NbtList st = nbt.getList("KStolen", 10);
        for (int i = 0; i < st.size(); i++) stolen.add(ItemStack.fromNbt(st.getCompound(i)));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_PLAYER_DEATH;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 4, state -> {
            String a = getAnim();
            if (!a.isEmpty()) return state.setAndContinue(RawAnimation.begin().thenPlayAndHold(a));
            if (getState() == 2) return state.setAndContinue(CRAWL);
            if (getState() == 1) return state.setAndContinue(SNEAK);
            if (isSitting()) return state.setAndContinue(SIT);
            return state.setAndContinue(IDLE);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
