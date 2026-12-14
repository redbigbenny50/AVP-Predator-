package com.predator.common.gameplay.entity.living.yautja;

import com.blib.api.common.data_sync.v1.model.DataUser;
import com.blib.api.common.goap.v1.GOAPUser;
import com.blib.api.common.inventory.v1.BLibInventory;
import com.blib.api.common.inventory.v1.BLibInventoryHolder;
import com.blib.api.common.pathfinding.v1.navigator.PathNavigator;
import com.blib.api.common.pathfinding.v1.navigator.PathNavigatorApi;
import com.blib.api.common.pathfinding.v1.navigator.PathNavigatorUser;
import com.just.ai.goap.Agent;
import com.just.ai.goap.graph.Graph;
import com.predator.common.debug.PredatorCasterTestMode;
import com.predator.common.debug.PredatorPathDebug;
import com.predator.common.debug.PredatorPathDiagnostics;
import com.predator.common.gameplay.debug.yautja.YautjaInventoryContainer;
import com.predator.common.gameplay.debug.yautja.YautjaInventoryMenu;
import com.predator.common.gameplay.effect.AdrenalineRushEffect;
import com.predator.common.gameplay.entity.living.yautja.ai.YautjaCombat;
import com.predator.common.gameplay.entity.living.yautja.ai.YautjaGOAP;
import com.predator.common.gameplay.entity.living.yautja.animation.YautjaAttackAnimation;
import com.predator.common.gameplay.entity.living.yautja.animation.YautjaBodyState;
import com.predator.common.gameplay.entity.living.yautja.caster.CasterState;
import com.predator.common.gameplay.entity.living.yautja.goal.YautjaBattleaxeSlamGoal;
import com.predator.common.gameplay.entity.living.yautja.goal.YautjaBowGoal;
import com.predator.common.gameplay.entity.living.yautja.goal.YautjaCloakGoal;
import com.predator.common.gameplay.entity.living.yautja.goal.YautjaDartGoal;
import com.predator.common.gameplay.entity.living.yautja.goal.YautjaFallBackGoal;
import com.predator.common.gameplay.entity.living.yautja.goal.YautjaNetGoal;
import com.predator.common.gameplay.entity.living.yautja.goal.YautjaPlasmaCasterGoal;
import com.predator.common.gameplay.entity.living.yautja.goal.YautjaSpearThrowGoal;
import com.predator.common.gameplay.entity.living.yautja.goal.YautjaThrowGoal;
import com.predator.common.gameplay.entity.living.yautja.path.YautjaClimb;
import com.predator.common.gameplay.entity.living.yautja.path.YautjaJump;
import com.predator.common.gameplay.entity.living.yautja.path.YautjaPathing;
import com.predator.common.gameplay.entity.living.yautja.path.YautjaWaterExit;
import com.predator.common.gameplay.entity.living.yautja.util.YautjaPredicates;
import com.predator.common.gameplay.item.combistick.CombiStickItem;
import com.predator.common.gameplay.item.combistick.CombiStickState;
import com.predator.common.registry.init.PredatorGameRules;
import com.predator.common.registry.init.PredatorMobEffects;
import com.predator.common.registry.init.PredatorSoundEvents;
import com.predator.common.registry.init.item.PredatorArmorItems;
import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.vehicle.Minecart;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class Yautja extends Monster implements DataUser, GOAPUser<Yautja>, PathNavigatorUser, BLibInventoryHolder {

    /** The class rank. Synced because the client needs it (deflect chance, names). */
    private static final EntityDataAccessor<String> DATA_TIER =
        SynchedEntityData.defineId(Yautja.class, EntityDataSerializers.STRING);

    /**
     * Armour set, rolled independently of the skin ({@link #DATA_VARIANT}), so every skin/armour combination occurs.
     */
    private static final EntityDataAccessor<String> DATA_ARMOR_VARIANT =
        SynchedEntityData.defineId(Yautja.class, EntityDataSerializers.STRING);

    /** Body markings (the skin), synced data so every observer, including on first pairing, draws the same yautja. */
    private static final EntityDataAccessor<String> DATA_VARIANT =
        SynchedEntityData.defineId(Yautja.class, EntityDataSerializers.STRING);

    /**
     * What kind of yautja this is (YautjaClass: Unblooded ... Ancient, and the Champions). Synced so the client shows
     * the right name; the tier itself is {@link #DATA_TIER}.
     */
    private static final EntityDataAccessor<String> DATA_CLASS =
        SynchedEntityData.defineId(Yautja.class, EntityDataSerializers.STRING);

    /** Which body model it is drawn with (YautjaBody). Synced: the renderer picks the geo from it. */
    private static final EntityDataAccessor<String> DATA_BODY =
        SynchedEntityData.defineId(Yautja.class, EntityDataSerializers.STRING);

    /**
     * Where the shoulder caster is in its cycle. Synced so the client plays the matching clip the moment it changes;
     * {@code caster.shoot} plays once, so guessing would drop or replay shots.
     */
    private static final EntityDataAccessor<Byte> DATA_CASTER_STATE =
        SynchedEntityData.defineId(Yautja.class, EntityDataSerializers.BYTE);

    /** Shackled once, disarmed for good: synced so the model hides its shoulder caster. See {@link #disarm}. */
    private static final EntityDataAccessor<Boolean> DATA_DISARMED =
        SynchedEntityData.defineId(Yautja.class, EntityDataSerializers.BOOLEAN);

    /**
     * Where the caster is pointing, in world degrees. Separate from head and body rotation: the caster tracks its own
     * target, and these tell observing clients where the gun is aimed.
     */
    private static final EntityDataAccessor<Float> DATA_CASTER_AIM_YAW =
        SynchedEntityData.defineId(Yautja.class, EntityDataSerializers.FLOAT);

    private static final EntityDataAccessor<Float> DATA_CASTER_AIM_PITCH =
        SynchedEntityData.defineId(Yautja.class, EntityDataSerializers.FLOAT);

    /**
     * Whether the yautja is holding a wall. Synced because, unlike speed or swimming, a client cannot tell climbing
     * from being shoved upward.
     */
    private static final EntityDataAccessor<Boolean> DATA_CLIMBING =
        SynchedEntityData.defineId(Yautja.class, EntityDataSerializers.BOOLEAN);

    /**
     * The last attack animation, stamped with a sequence number. Attacks are decided on the server but Az clips
     * dispatch on the client; without the counter two identical stabs in a row would write the same byte and the second
     * would not play. The low ATTACK_CLIP_BITS bits carry the clip, the rest the counter.
     */
    private static final EntityDataAccessor<Byte> DATA_ATTACK_ANIMATION =
        SynchedEntityData.defineId(Yautja.class, EntityDataSerializers.BYTE);

    /**
     * The bow clips. The bow goal runs on the server but Az clips play on the client, so the server writes the bow
     * state here: the low two bits are raised (1) or lowered (2), the rest a shot counter so every shot plays.
     */
    private static final EntityDataAccessor<Byte> DATA_BOW_ANIMATION =
        SynchedEntityData.defineId(Yautja.class, EntityDataSerializers.BYTE);

    /** Blocks per tick below which there is no reliable travel direction to read a pitch from. */
    private static final double SWIM_PITCH_MOVEMENT_FLOOR = 0.002;

    /** Straight up and straight down are both reachable; past vertical would read as a backflip. */
    private static final float SWIM_PITCH_LIMIT = 85.0F;

    /** Per-tick approach fraction. Roughly a third of a second to settle, which reads as a body, not a gimbal. */
    private static final float SWIM_PITCH_SMOOTHING = 0.18F;

    /** NBT key, so {@code /summon avp_predator:yautja_jungle ~ ~ ~ {Variant:"tiger"}} works. */
    private static final String VARIANT_TAG = "Variant";

    private static final String ARMOR_VARIANT_TAG = "ArmorVariant";

    private static final String TIER_TAG = "Tier";

    private static final String CLASS_TAG = "Class";

    private static final String BODY_TAG = "Body";

    /**
     * Set by a spawn egg's entity data, or {@code /summon avp_predator:yautja_jungle ~ ~ ~ {SpawnClass:"elder"}}. A
     * separate key from "Class", never saved: a spawn egg's data is merged after finalizeSpawn into a tag that already
     * holds Class, so only SpawnClass says "an egg asked for this". When present, class, tier, body, skin, armour and
     * grenades are rolled again for that class.
     */
    private static final String SPAWN_CLASS_TAG = "SpawnClass";

    /**
     * The look came from saved data, so finalizeSpawn must not roll over it: /summon loads NBT before finalizeSpawn, so
     * {@code {Variant:"tiger"}} would otherwise be lost. Not saved.
     */
    private boolean lookFromSave;

    private final YautjaAnimationDispatcher animationDispatcher;

    /**
     * Client-side only: the caster state the animation track was last told about. An edge detector, since dispatching
     * every tick would restart {@code caster.shoot} each frame.
     */
    private CasterState lastDispatchedCasterState = CasterState.STOWED;

    /**
     * Client-side only: the locomotion clip the full-body track was last told about. Starts null so the first client
     * tick always dispatches; otherwise a yautja spawning still would sit in its bind pose (T-pose).
     */
    private YautjaBodyState lastDispatchedBodyState;

    /**
     * Client-side only: swim tilt in degrees, positive nose-down. Smoothed, since the one-tick travel angle jitters and
     * cannot ease back to level once the yautja stops.
     */
    private float clientSwimPitch;

    public Yautja(EntityType<? extends Yautja> entityType, Level level) {
        super(entityType, level);
        this.animationDispatcher = new YautjaAnimationDispatcher(this);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, YautjaVariant.NORMAL.serializedName());
        builder.define(DATA_ARMOR_VARIANT, YautjaArmorVariant.REGULAR.serializedName());
        builder.define(DATA_TIER, YautjaTier.DEFAULT.serializedName());
        builder.define(DATA_CLASS, YautjaClass.DEFAULT.serializedName());
        builder.define(DATA_BODY, YautjaBody.JUNGLE.serializedName());
        builder.define(DATA_CASTER_STATE, CasterState.STOWED.id());
        builder.define(DATA_DISARMED, false);
        builder.define(DATA_CASTER_AIM_YAW, 0.0F);
        builder.define(DATA_CASTER_AIM_PITCH, 0.0F);
        builder.define(DATA_CLIMBING, false);
        builder.define(DATA_CRAWLING, false);
        builder.define(DATA_CLIMB_VAULTING, false);
        builder.define(DATA_CLIMB_HANGING, false);
        builder.define(DATA_CLIMB_FAST, false);
        builder.define(DATA_DODGE_SEQUENCE, (byte) 0);
        builder.define(DATA_EVADE_CLIP, (byte) 0);
        builder.define(DATA_HUNTER, false);
        builder.define(DATA_ROAR_SEQUENCE, (byte) 0);
        builder.define(DATA_ATTACK_ANIMATION, (byte) 0);
        builder.define(DATA_BOW_ANIMATION, (byte) 0);
    }

    public YautjaVariant getVariant() {
        return YautjaVariant.byName(entityData.get(DATA_VARIANT));
    }

    public void setVariant(YautjaVariant variant) {
        entityData.set(DATA_VARIANT, variant.serializedName());
    }

    public YautjaArmorVariant getArmorVariant() {
        return YautjaArmorVariant.byName(entityData.get(DATA_ARMOR_VARIANT));
    }

    public void setArmorVariant(YautjaArmorVariant variant) {
        entityData.set(DATA_ARMOR_VARIANT, variant.serializedName());
    }

    public YautjaTier getTier() {
        return YautjaTier.byName(entityData.get(DATA_TIER));
    }

    /**
     * Applies the tier's attributes at once and heals to full; raising max health alone would leave a promoted yautja
     * badly wounded.
     */
    public void setTier(YautjaTier tier) {
        // There are no Unblooded Hunters. setHunter raises an Unblooded; this covers the other order (a Hunter told to
        // be
        // Unblooded by an old hunt record or the debug command).
        if (tier == YautjaTier.UNBLOODED && isHunter()) {
            tier = YautjaTier.YOUNGBLOOD;
        }

        entityData.set(DATA_TIER, tier.serializedName());

        // The look follows the rank: a hunt-set Youngblood must look like one (a Brute in Youngblood skin). A class
        // that
        // already has this tier is left alone.
        if (getYautjaClass().tier() != tier) {
            setClassAndRollLook(YautjaClass.randomForTier(tier, random));

            // The kit follows the rank too (a Youngblood's limited loadout). Server only - the client never rolls.
            if (!level().isClientSide) {
                rollLoadout();
            }
        }

        applyTierAttributes();
        setHealth(getMaxHealth());
    }

    public YautjaClass getYautjaClass() {
        return YautjaClass.byName(entityData.get(DATA_CLASS));
    }

    public YautjaBody getBody() {
        return YautjaBody.byName(entityData.get(DATA_BODY));
    }

    public void setBody(YautjaBody body) {
        entityData.set(DATA_BODY, body.serializedName());
    }

    /**
     * Makes this yautja a member of {@code yautjaClass}: its tier, and a body, skin and armour set rolled from that
     * class's lists. Writes the tier straight to the data without healing or applying attributes - the callers do that,
     * so this and setTier cannot loop.
     */
    public void setClassAndRollLook(YautjaClass yautjaClass) {
        entityData.set(DATA_CLASS, yautjaClass.serializedName());
        entityData.set(DATA_TIER, yautjaClass.tier().serializedName());
        setBody(yautjaClass.randomBody(random));
        setVariant(yautjaClass.randomSkin(random));
        setArmorVariant(yautjaClass.randomArmor(random));
    }

    /**
     * Champions get a bonus to their tier; 1.0 for everyone else. Applied to health, armour, toughness, melee, caster,
     * thrown and tech damage; read from avp_predator-tiers.json ({@code champion_bonus}).
     */
    public double championScale() {
        return getYautjaClass().isChampion()
            ? 1.0 + com.predator.common.config.YautjaTierConfig.championBonus()
            : 1.0;
    }

    /**
     * Pick-block gives the egg for this yautja's class. Vanilla looks it up by entity type, and all yautja eggs share
     * one type.
     */
    @Override
    public @Nullable ItemStack getPickResult() {
        var egg = switch (getYautjaClass()) {
            case UNBLOODED -> com.predator.common.registry.init.item.block.PredatorSpawnEggItems.YAUTJA_UNBLOODED_SPAWN_EGG;
            case YOUNGBLOOD -> com.predator.common.registry.init.item.block.PredatorSpawnEggItems.YAUTJA_YOUNGBLOOD_SPAWN_EGG;
            case BLOODED -> com.predator.common.registry.init.item.block.PredatorSpawnEggItems.YAUTJA_SPAWN_EGG;
            case ELITE -> com.predator.common.registry.init.item.block.PredatorSpawnEggItems.YAUTJA_ELITE_SPAWN_EGG;
            case ELDER -> com.predator.common.registry.init.item.block.PredatorSpawnEggItems.YAUTJA_ELDER_SPAWN_EGG;
            case CLAN_LEADER -> com.predator.common.registry.init.item.block.PredatorSpawnEggItems.YAUTJA_CLAN_LEADER_SPAWN_EGG;
            case ANCIENT -> com.predator.common.registry.init.item.block.PredatorSpawnEggItems.YAUTJA_ANCIENT_SPAWN_EGG;
            case WOLF -> com.predator.common.registry.init.item.block.PredatorSpawnEggItems.YAUTJA_WOLF_SPAWN_EGG;
        };

        return new ItemStack(egg.get());
    }

    /** The name shown for it (Jade, death messages, an unnamed mob) follows its class. */
    @Override
    protected net.minecraft.network.chat.@NotNull Component getTypeName() {
        return net.minecraft.network.chat.Component.translatable(getYautjaClass().translationKey());
    }

    /**
     * Writes the tier's numbers onto the live attributes. Done here, not in the static createYautjaAttributes(), which
     * is shared by every yautja and knows no tier.
     */
    public void applyTierAttributes() {
        var tier = getTier();
        var hunter = isHunter();

        var bonus = (huntReturn ? HUNT_RETURN_BONUS : 1.0) * championScale();

        set(Attributes.MAX_HEALTH, tier.health(hunter) * bonus);
        set(Attributes.ARMOR, tier.armor(hunter) * bonus);
        set(Attributes.ARMOR_TOUGHNESS, tier.toughness(hunter) * bonus);
        set(Attributes.ATTACK_DAMAGE, tier.damage(hunter) * bonus);
        set(Attributes.KNOCKBACK_RESISTANCE, Math.min(1.0, tier.knockbackResistance() * championScale()));

        if (huntedPlayer != null) {
            set(Attributes.FOLLOW_RANGE, HUNTER_FOLLOW_RANGE);
        }
    }

    private void set(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, double value) {
        var instance = getAttribute(attribute);

        if (instance != null) {
            instance.setBaseValue(value);
        }
    }

    // -----------------------------------------------------------------------------------------------------------
    // Pathfinding and GOAP
    // -----------------------------------------------------------------------------------------------------------

    /**
     * Dry-ground routing, used while hunting rather than chasing. Water pathing is off so a stalking yautja never walks
     * into water, which shorts the cloak. See {@link YautjaPathing}.
     */
    private PathNavigator stalkNavigator;

    /** Water is just more ground here, and it will dive after anything hiding under the surface. */
    private PathNavigator pursuitNavigator;

    private int lastMeleeAttackTick;

    /**
     * Implementing PathNavigatorUser is what routes the yautja through BLib's pathfinder ({@code NeoMoveToPosAction}
     * checks the interface). Which navigator comes back decides water: the same crossing must be off-limits while
     * stalking and fine while chasing, which no single cost can do.
     */
    @Override
    public PathNavigatorApi getPathNavigator() {
        var pursuing = getTarget() != null;

        // Built on first use, not in the constructor: entities exist on the client too, and each navigator registers a
        // terrain cache. Only server-side GOAP calls this.
        if (pursuing) {
            if (pursuitNavigator == null) {
                pursuitNavigator = YautjaPathing.createPursuitNavigator(level(), (float) getAttributeValue(Attributes.FOLLOW_RANGE));
            }

            return pursuitNavigator;
        }

        if (stalkNavigator == null) {
            stalkNavigator = YautjaPathing.createStalkNavigator(level(), (float) getAttributeValue(Attributes.FOLLOW_RANGE));
        }

        return stalkNavigator;
    }

    @Override
    public Graph<Yautja> blib$getGOAPGraphOrNull() {
        return YautjaGOAP.GRAPH;
    }

    @Override
    public Agent.Builder<Yautja> blib$applyGOAPAgentProperties(Agent.Builder<Yautja> builder) {
        return YautjaGOAP.applyAgentProperties(builder);
    }

    /**
     * Server tick before which the yautja counts as not bored, so it rests instead of roaming. The wander action sets
     * it on arrival; without it IS_BORED (no target) could never go false and the yautja would roam forever without
     * idling. Not saved.
     */
    private int restUntilTick;

    // -----------------------------------------------------------------------------------------------------------
    // Weapon rack
    // -----------------------------------------------------------------------------------------------------------

    private static final String NBT_INVENTORY = "inventory";

    /**
     * Rack slots: two rows of eight. The loadout needs nine at worst (potions do not stack); the held weapon is in the
     * hand. Smaller old saves load into the first slots. Public: the debug inventory menu sizes itself from this.
     */
    public static final int INVENTORY_SIZE = 16;

    /** findHealingSlot's answer when the healing item is the one in hand rather than on the rack. */
    public static final int HAND_HEALING_SLOT = -2;

    /**
     * What it carries but is not holding: a {@code BLibInventory} behind {@code BLibInventoryHolder}, like the
     * marine's, so code written against that interface works here. The rack exists so it can change weapons mid-fight.
     */
    private final BLibInventory inventory = new BLibInventory(INVENTORY_SIZE);

    /** Server-side: whether caster test mode has this yautja pinned. Not saved. */
    private boolean casterTestFrozen;

    public boolean isCasterTestFrozen() {
        return casterTestFrozen;
    }

    public void setCasterTestFrozen(boolean frozen) {
        this.casterTestFrozen = frozen;
    }

    /** Server-side: the target the drawn weapon was last chosen for. Not saved; a fresh fight re-picks. */
    @Nullable
    private LivingEntity lastMatchedTarget;

    /**
     * Set when a player puts something in this yautja's hand through the debug menu; cleared when they take it out.
     * While set, the yautja must use that item. Only the menu touches it.
     */
    private boolean debugWeaponLocked;

    // ---------------------------------------------------------------- the hunt (see HuntDirector)

    /** The player this Hunter was sent for, or null for any ordinary yautja. Saved. */
    private @Nullable java.util.UUID huntedPlayer;

    /** Phase 3: the return, armour restored and +10% to every stat. Saved. */
    private boolean huntReturn;

    /**
     * Set by the director each second from the prey's hotbar: a weaponless prey is fought bare-handed, all weapons put
     * away, wrist blades included. Not saved.
     */
    private boolean huntBareHanded;

    public @Nullable java.util.UUID getHuntedPlayer() {
        return huntedPlayer;
    }

    public void setHuntedPlayer(@Nullable java.util.UUID player) {
        this.huntedPlayer = player;
    }

    public boolean isHuntReturn() {
        return huntReturn;
    }

    /** Phase 3. Re-applies the tier so the +10% lands at once. */
    public void setHuntReturn(boolean huntReturn) {
        this.huntReturn = huntReturn;
        applyTierAttributes();
    }

    public boolean isHuntBareHanded() {
        return huntBareHanded;
    }

    public void setHuntBareHanded(boolean bareHanded) {
        if (this.huntBareHanded != bareHanded) {
            this.huntBareHanded = bareHanded;
            forceWeaponRepick();
        }
    }

    /** {@return whether its weapons may come out} Everything except a bare-handed fight. */
    public boolean mayUseWeapons() {
        return !huntBareHanded;
    }

    /**
     * {@return whether the shoulder caster may come out} Not in a bare-handed fight, and not once the chest piece has
     * broken off.
     */
    public boolean mayUseCaster() {
        return carriesCaster() && mayUseWeapons() && hasChestPiece();
    }

    /** {@return whether it belongs to a clan that always closes to melee} See YautjaClan.MIDNIGHT. */
    public boolean closesIn() {
        return com.predator.common.gameplay.clan.YautjaClan.ofYautja(this).closesIn();
    }

    /** {@return whether its target is somewhere it cannot walk to} Flying, gliding or hanging in the air. */
    private boolean targetOutOfReach() {
        var target = getTarget();
        return target != null && com.predator.common.gameplay.entity.living.yautja.caster.PlasmaCaster.isOutOfReach(target);
    }

    /**
     * {@return whether the bow, darts, plasma shuriken and thrown spear may come out} Never for a clan that closes in.
     */
    public boolean mayUseRangedWeapons() {
        return mayUseWeapons() && !closesIn();
    }

    /** {@return whether the whip may come out} Never for a clan that closes in. */
    public boolean mayUseWhip() {
        return mayUseWeapons() && !closesIn();
    }

    /** {@return whether the shoulder caster may come out} A clan that closes in uses it only on prey out of reach. */
    public boolean mayUseRangedCaster() {
        return mayUseCaster() && (!closesIn() || targetOutOfReach());
    }

    /**
     * Unblooded and Youngblood carry no shoulder caster (hidden on the model and never deployed) unless they are a
     * Hunter; Blooded and up always do. A shackled yautja never does.
     */
    public boolean carriesCaster() {
        // A shackled yautja has no caster any more (see disarm).
        if (isDisarmed()) {
            return false;
        }

        return isHunter() || getTier().ordinal() > YautjaTier.YOUNGBLOOD.ordinal();
    }

    /** {@return whether it has been shackled and stripped of its weapons} Saved; never undone. */
    public boolean isDisarmed() {
        return entityData.get(DATA_DISARMED);
    }

    /**
     * Called when the shackles go on (Shackles.bind): everything in its hands and on its rack goes, and its shoulder
     * caster, for good - released, it still has none (rollLoadout is skipped). Healing items stay (a bound yautja still
     * heals) and so does its armour. It still fights bare-handed.
     */
    public void disarm() {
        if (level().isClientSide) {
            return;
        }

        entityData.set(DATA_DISARMED, true);
        setCasterState(CasterState.STOWED);

        if (isUsingItem()) {
            stopUsingItem();
        }

        for (var slot : new EquipmentSlot[] { EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND }) {
            if (!isHealingItem(getItemBySlot(slot))) {
                setItemSlot(slot, ItemStack.EMPTY);
            }
        }

        for (var i = 0; i < inventory.getSize(); i++) {
            if (!isHealingItem(inventory.getItemStack(i))) {
                inventory.setItemStack(i, ItemStack.EMPTY);
            }
        }
    }

    // ---------------------------------------------------------------- the wounded escape (see HuntDirector.escape)

    /** It escapes when damaged near death: at 10% of its health. */
    public static final float ESCAPE_HEALTH_FRACTION = 0.10F;

    /** The phase-2 escape has been used (or could not be). Saved. */
    private boolean huntEscaped;

    /** This death is already on its killer's clan record. Not saved: a death happens once. */
    private boolean clanKillCounted;

    /** Set only while a /kill-class hit is being applied, so the escape clamp never refuses one. */
    private boolean bypassingDamage;

    public boolean hasHuntEscaped() {
        return huntEscaped;
    }

    public void setHuntEscaped(boolean escaped) {
        this.huntEscaped = escaped;
    }

    /** {@return whether a hit may not take it below the escape threshold yet} - a phase-2 Hunter that has not fled. */
    private boolean holdsForEscape() {
        return huntedPlayer != null && !huntReturn && !huntEscaped && !bypassingDamage && !level().isClientSide;
    }

    /**
     * One big hit cannot skip the escape: a blow that would take a phase-2 Hunter past the threshold leaves it there,
     * and it flees next tick. Only health loss is clamped, and /kill (bypasses_invulnerability) is never held back.
     */
    @Override
    public void setHealth(float health) {
        if (holdsForEscape() && health < getHealth()) {
            health = Math.max(health, getMaxHealth() * ESCAPE_HEALTH_FRACTION);
        }

        super.setHealth(health);
    }

    /** The tick its chain whip is ready again. Read by the caster, which leaves a flyer to the whip while it is. */
    private int whipReadyTick;

    public int getWhipReadyTick() {
        return whipReadyTick;
    }

    public void setWhipReadyTick(int tick) {
        this.whipReadyTick = tick;
    }

    /** The caster gate closed (a bare-handed fight, or the chest piece lost): fold it away. */
    private void putCasterAway() {
        if (getCasterState() != com.predator.common.gameplay.entity.living.yautja.caster.CasterState.STOWED) {
            setCasterState(com.predator.common.gameplay.entity.living.yautja.caster.CasterState.STOWED);
        }
    }

    /**
     * A ranged weapon's gate closed (a closing-in clan's prey came back within reach): lower a drawn bow. Its blades
     * and a chain hook in flight are left alone - those are how it fights up close.
     */
    private void putRangedAway() {
        if (isUsingItem()) {
            stopUsingItem();
        }

        getAnimationDispatcher().bowPutaway();
    }

    /** The weapon gate closed: lower a drawn bow and let go of a chain hook. */
    private void putWeaponsAway() {
        if (isUsingItem()) {
            stopUsingItem();
        }

        // The bow goal cannot lower the bow once gated off, so it is put away here (idempotent).
        getAnimationDispatcher().bowPutaway();

        com.predator.common.gameplay.whip.WhipGrapple.release(this);
    }

    /**
     * No vanilla equipment drops (armour or weapon): every drop comes from YautjaLootTable, plus a Hunter's one random
     * armour piece (dropHunterArmourPiece). Hunters are the only source of armour, and one weapon at most drops.
     */
    @Override
    protected float getEquipmentDropChance(@NotNull EquipmentSlot slot) {
        return 0.0F;
    }

    /** The Hunter's return buff: +10% to all stats, every Hunter tier. */
    public static final double HUNT_RETURN_BONUS = 1.10;

    /** A Hunter can follow its prey this far, so one sent from out of sight does not forget the player on arrival. */
    private static final double HUNTER_FOLLOW_RANGE = 64.0;

    // ---------------------------------------------------------------- a blow held for its impact frame

    private @Nullable LivingEntity pendingStrikePrey;

    private float pendingStrikeDamage;

    private YautjaAttackAnimation pendingStrikeStep = YautjaAttackAnimation.NONE;

    private int pendingStrikeTick;

    /** Holds a blow until its clip's impact frame. A new blow replaces a pending one. */
    public void setPendingStrike(LivingEntity prey, float damage, YautjaAttackAnimation step, int tick) {
        this.pendingStrikePrey = prey;
        this.pendingStrikeDamage = damage;
        this.pendingStrikeStep = step;
        this.pendingStrikeTick = tick;
    }

    public @Nullable LivingEntity getPendingStrikePrey() {
        return pendingStrikePrey;
    }

    public float getPendingStrikeDamage() {
        return pendingStrikeDamage;
    }

    public YautjaAttackAnimation getPendingStrikeStep() {
        return pendingStrikeStep;
    }

    public int getPendingStrikeTick() {
        return pendingStrikeTick;
    }

    public void clearPendingStrike() {
        this.pendingStrikePrey = null;
        this.pendingStrikeStep = YautjaAttackAnimation.NONE;
    }

    /** Set by {@link #forceWeaponRepick()}; consumed on the next tick. */
    private boolean weaponRepickQueued;

    @Override
    public BLibInventory getInventory() {
        return inventory;
    }

    /**
     * The debug inventory hook (YautjaInventoryMenu). Only in creative, with an empty main hand and the
     * yautjaDebugInventory game rule on; otherwise ordinary interaction.
     */
    @Override
    public @NotNull InteractionResult mobInteract(@NotNull Player player, @NotNull InteractionHand hand) {
        if (
            hand == InteractionHand.MAIN_HAND
                && player.isCreative()
                && player.getMainHandItem().isEmpty()
                && PredatorGameRules.isYautjaDebugInventoryEnabled(level())
        ) {
            if (!level().isClientSide && player instanceof ServerPlayer serverPlayer) {
                // One argument: the two-arg openMenu is NeoForge-only; the yautja's id reaches the client through the
                // menu's data
                // slot.
                serverPlayer.openMenu(
                    new SimpleMenuProvider(
                        (containerId, playerInventory, ignored) -> new YautjaInventoryMenu(
                            containerId,
                            playerInventory,
                            new YautjaInventoryContainer(this),
                            this
                        ),
                        getDisplayName()
                    )
                );
            }

            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        return super.mobInteract(player, hand);
    }

    /** {@return this yautja's animation dispatcher} Public for the bow goal, which drives raise/loose/lower. */
    public YautjaAnimationDispatcher getAnimationDispatcher() {
        return animationDispatcher;
    }

    /**
     * {@return whether this yautja carries any of {@code item}, in its rack or its hand} Presence, never count: a
     * yautja's ammunition is infinite while it carries at least one, and nothing it fires is taken from it.
     */
    public boolean hasAmmo(net.minecraft.world.item.Item item) {
        return getMainHandItem().is(item) || inventory.hasItem(item);
    }

    /** {@return whether it is hurt badly enough to want to break off and recover} */
    public boolean needsRecovery() {
        return getHealth() <= getMaxHealth() * RECOVERY_HEALTH_FRACTION;
    }

    /** {@return whether it carries anything it can heal with} */
    public boolean hasHealingItem() {
        if (isHealingItem(getMainHandItem())) {
            return true;
        }

        for (var slot = 0; slot < inventory.getSize(); slot++) {
            if (isHealingItem(inventory.getItemStack(slot))) {
                return true;
            }
        }

        return false;
    }

    /**
     * {@return whether a yautja can heal itself with this stack} A drinkable Healing II potion, or anything in
     * PredatorItemTags.YAUTJA_HEALING_ITEMS (empty unless a data pack fills it). Potions are recognised by contents,
     * since every potion is the same item. Potions constants are read here, not held statically, so this class never
     * forces vanilla's Potions to register early.
     */
    public static boolean isHealingItem(ItemStack stack) {
        if (stack.is(com.predator.common.registry.tag.PredatorItemTags.YAUTJA_HEALING_ITEMS)) {
            return true;
        }

        if (!stack.is(net.minecraft.world.item.Items.POTION)) {
            return false;
        }

        var contents = stack.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);

        return contents != null && contents.is(net.minecraft.world.item.alchemy.Potions.STRONG_HEALING);
    }

    /**
     * Share of its damage a yautja deals to a player (20% less than to anything else). Applied in
     * MixinPlayer_YautjaDamageToPlayers, so it covers every weapon.
     */
    public static float DAMAGE_TO_PLAYERS_MULTIPLIER = 0.8F;

    // ---------------------------------------------------------------- trip mines (see YautjaMines)

    /** Where this yautja's mines stand, so the cap can count them and its death can clear them. Saved. */
    private final java.util.List<net.minecraft.core.BlockPos> placedMines = new java.util.ArrayList<>();

    public java.util.List<net.minecraft.core.BlockPos> getPlacedMines() {
        return placedMines;
    }

    /** Set once its carried grenade has been dropped, so a repeated die() call never drops a second. */
    private boolean grenadeDropped;

    /** Set once a dead Hunter has left its gauntlet, so a repeated die() call never leaves a second one. */
    private boolean selfDestructLeft;

    /**
     * Its mines go with it, dropping nothing, unless one is already counting down. A Hunter sets its gauntlet down as a
     * block where it fell with the self-destruct counting (the usual countdown, and it can be disarmed); with the
     * self-destruct game rule off the gauntlet is left unarmed.
     */
    @Override
    public void die(net.minecraft.world.damagesource.@NotNull DamageSource damageSource) {
        super.die(damageSource);

        if (level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            YautjaMines.disarmAll(serverLevel, this);

            // Clan History record: a yautja of this clan killed by a player (a projectile or grenade counts for its
            // thrower).
            // Once per death.
            if (!clanKillCounted && damageSource.getEntity() instanceof net.minecraft.server.level.ServerPlayer killer) {
                clanKillCounted = true;
                com.predator.common.gameplay.hunt.HuntLedger.get(serverLevel.getServer())
                    .countClanKill(
                        killer.getUUID(),
                        com.predator.common.gameplay.clan.YautjaClan.ofYautja(this).id(),
                        isHunter(),
                        getYautjaClass().isChampion()
                    );
            }

            if (!grenadeDropped) {
                grenadeDropped = true;
                dropCarriedGrenade();
            }

            if (isHunter() && !selfDestructLeft) {
                selfDestructLeft = true;
                leaveArmedGauntlet(serverLevel);
                dropHunterArmourPiece();

                if (huntedPlayer != null) {
                    com.predator.common.gameplay.hunt.HuntDirector.onHunterKilled(serverLevel, this, damageSource);
                }
            }
        }
    }

    /** Hunters are the only source of yautja armour: one of the four pieces at random, whether or not it broke off. */
    private void dropHunterArmourPiece() {
        var pieces = new net.minecraft.world.item.Item[] {
            com.predator.common.registry.init.item.PredatorArmorItems.JUNGLE_PREDATOR_HELMET.get(),
            com.predator.common.registry.init.item.PredatorArmorItems.JUNGLE_PREDATOR_CHESTPLATE.get(),
            com.predator.common.registry.init.item.PredatorArmorItems.JUNGLE_PREDATOR_LEGGINGS.get(),
            com.predator.common.registry.init.item.PredatorArmorItems.JUNGLE_PREDATOR_BOOTS.get()
        };

        spawnAtLocation(new ItemStack(pieces[getRandom().nextInt(pieces.length)]));
    }

    private void leaveArmedGauntlet(net.minecraft.server.level.ServerLevel level) {
        var gauntlet = new net.minecraft.world.item.ItemStack(com.predator.common.registry.init.item.PredatorItems.GAUNTLET.get());

        // With the self-destruct rule off it is left unarmed, so it cannot start counting under a player later.
        if (com.predator.common.registry.init.PredatorGameRules.isSelfDestructEnabled(level)) {
            // Armed by hand, not through GauntletSelfDestruct.arm (which takes a Player): the same two components, with
            // this
            // Hunter as the armer so the blast is credited to it.
            gauntlet.set(com.predator.common.registry.init.PredatorDataComponents.DESTRUCT_ARMED.get(), true);
            gauntlet.set(com.predator.common.registry.init.PredatorDataComponents.DESTRUCT_ARMER.get(), getUUID());
        }

        // Set down exactly as a player sets one down; placing an armed one starts the countdown, panels, beeps, laugh
        // and
        // marker (GauntletBlockEntity.placeGauntlet).
        var spot = findGauntletSpot(level);

        if (spot != null) {
            level.setBlock(spot, com.predator.common.registry.init.PredatorBlocks.GAUNTLET_BLOCK.get().defaultBlockState(), 3);

            if (level.getBlockEntity(spot) instanceof com.predator.common.gameplay.block.entity.GauntletBlockEntity block) {
                block.placeGauntlet(gauntlet);
                level.playSound(
                    null,
                    spot,
                    net.minecraft.sounds.SoundEvents.NETHERITE_BLOCK_PLACE,
                    net.minecraft.sounds.SoundSource.BLOCKS,
                    0.8F,
                    1.1F
                );
                return;
            }
        }

        // Nowhere to set it down (mid-air, deep water, a tight tunnel): it falls as an item, and an armed one starts
        // counting
        // here so it behaves the same.
        com.predator.common.gameplay.gauntlet.destruct.GauntletSelfDestruct.startCountdown(level, gauntlet, position());
        spawnAtLocation(gauntlet);
    }

    /** How far from where it fell the gauntlet may be set down. */
    private static final int GAUNTLET_SPOT_RADIUS = 3;

    /**
     * The nearest spot to where it died that a player could set a gauntlet down (replaceable, on a sturdy top face, as
     * GauntletItem.useOn checks). Searched outward from its feet, a few blocks down first.
     */
    private @org.jetbrains.annotations.Nullable net.minecraft.core.BlockPos findGauntletSpot(net.minecraft.server.level.ServerLevel level) {
        var feet = blockPosition();
        net.minecraft.core.BlockPos best = null;
        var bestDistance = Double.MAX_VALUE;

        for (var dy = -GAUNTLET_SPOT_RADIUS - 2; dy <= 2; dy++) {
            for (var dx = -GAUNTLET_SPOT_RADIUS; dx <= GAUNTLET_SPOT_RADIUS; dx++) {
                for (var dz = -GAUNTLET_SPOT_RADIUS; dz <= GAUNTLET_SPOT_RADIUS; dz++) {
                    var pos = feet.offset(dx, dy, dz);
                    var distance = pos.distSqr(feet);

                    if (distance >= bestDistance || !level.isInWorldBounds(pos)) {
                        continue;
                    }

                    var below = pos.below();

                    if (
                        level.getBlockState(pos).canBeReplaced() && level.getBlockState(below)
                            .isFaceSturdy(level, below, net.minecraft.core.Direction.UP)
                    ) {
                        best = pos.immutable();
                        bestDistance = distance;
                    }
                }
            }
        }

        return best;
    }

    // ---------------------------------------------------------------- healing (see YautjaHealing)

    private int nextHealTick;

    public int getNextHealTick() {
        return nextHealTick;
    }

    public void setNextHealTick(int tick) {
        this.nextHealTick = tick;
    }

    /** {@return the rack slot of a healing item, HAND_HEALING_SLOT if it is in the hand, or -1} */
    public int findHealingSlot() {
        if (isHealingItem(getMainHandItem())) {
            return HAND_HEALING_SLOT;
        }

        for (var slot = 0; slot < inventory.getSize(); slot++) {
            if (isHealingItem(inventory.getItemStack(slot))) {
                return slot;
            }
        }

        return -1;
    }

    /** At or below this share of max health a yautja counts as needing to recover. */
    public static float RECOVERY_HEALTH_FRACTION = 0.5F;

    /**
     * {@return whether this yautja must keep what is in its hand} The debug-menu flag, and only while the game rule is
     * on. The lock holds even if the hand empties (a disc in flight); taking the item out through the menu releases it.
     */
    public boolean isWeaponLocked() {
        return debugWeaponLocked && PredatorGameRules.isYautjaDebugInventoryEnabled(level());
    }

    public void setDebugWeaponLocked(boolean locked) {
        this.debugWeaponLocked = locked;
    }

    /**
     * Forces a fresh weapon pick on the next tick. Weapons are otherwise only re-matched when the target changes; the
     * debug inventory calls this on close.
     */
    public void forceWeaponRepick() {
        // A flag, not just a cleared cache: an idle yautja has no target, so "target != lastMatchedTarget" would stay
        // false
        // and the repick would never run.
        weaponRepickQueued = true;
        lastMatchedTarget = null;
    }

    /**
     * Draws the weapon that suits the prey, stowing whatever was in hand. Honour first: it matches the prey's weapon
     * (sword for sword, axe for axe), a courtesy rather than the optimal choice; otherwise it picks by range. If the
     * rack lacks the answer it keeps what it has.
     */
    public void matchWeaponTo(@Nullable LivingEntity target) {
        if (level().isClientSide) {
            return;
        }

        // A weapon placed in its hand by the debug menu stays there. See isWeaponLocked.
        if (isWeaponLocked()) {
            return;
        }

        // A bare-handed hunt: whatever is in the hand goes back on the rack, and nothing comes out.
        if (huntBareHanded) {
            var held = getMainHandItem();

            if (!held.isEmpty() && inventory.addItemStack(held.copy()) instanceof BLibInventory.AddResult.Success) {
                setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);

                playWeaponSwapSound(held.getItem(), false);
            }

            return;
        }

        // Honour first (sword against sword, axe against axe, the spear against tridents and bows); only when that asks
        // for
        // something it lacks does it pick by range: ranged weapon at a distance, melee up close.
        var honour = weaponMatching(target);
        var wanted = honour != null && (getMainHandItem().is(honour) || inventory.hasItem(honour)) ? honour : weaponForRange(target);

        if (wanted == null || getMainHandItem().is(wanted)) {
            return;
        }

        // No "empty rack means empty hands" rule: drawing a weapon removes it from the rack, so a yautja holding its
        // only
        // weapon has an empty rack by design.
        if (!inventory.hasItem(wanted)) {
            return;
        }

        // RemoveResult is sealed (Success, Partial, InventoryEmpty) and never null, so match on Success.
        if (!(inventory.removeItem(wanted) instanceof BLibInventory.RemoveResult.Success)) {
            return;
        }

        // Stow first and check it landed: setItemSlot overwrites the main hand, so a failed stow on a full rack would
        // destroy
        // the weapon. If it cannot be stored, the swap is abandoned and the drawn weapon goes back.
        var stowed = getMainHandItem().copy();

        if (!stowed.isEmpty() && !(inventory.addItemStack(stowed) instanceof BLibInventory.AddResult.Success)) {
            inventory.addItemStack(new ItemStack(wanted));

            return;
        }

        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(wanted));

        // Equip / put-away sounds, only here where it actually swaps weapons (spawn loadout and debug menu stay
        // silent).
        // Drawing one with a sound wins over stowing one.
        if (!playWeaponSwapSound(wanted, true)) {
            playWeaponSwapSound(stowed.getItem(), false);
        }
    }

    /** {@return whether {@code item} has a draw / stow sound, which is then played} */
    private boolean playWeaponSwapSound(Item item, boolean drawn) {
        if (item instanceof com.predator.common.gameplay.item.battleaxe.BattleaxeItem) {
            com.predator.common.gameplay.item.battleaxe.BattleaxeSounds.playEquip(this, drawn);

            return true;
        }

        if (item instanceof com.predator.common.gameplay.item.PlasmaSwordItem) {
            com.predator.common.gameplay.item.PlasmaSwordItem.playEquip(this, drawn);

            return true;
        }

        return false;
    }

    /** Ticks between re-checking whether the fight's distance calls for the other weapon. */
    private static final int WEAPON_RANGE_CHECK_TICKS = 20;

    /** Beyond this it wants its ranged weapon, within the other its melee one; between, it keeps what it holds. */
    private static final double RANGED_FROM = 8.0D;

    private static final double MELEE_WITHIN = 5.0D;

    /** {@return the weapon the distance calls for, or null to keep the current one} */
    private @Nullable Item weaponForRange(@Nullable LivingEntity target) {
        if (target == null) {
            return null;
        }

        var distance = distanceTo(target);

        // A clan that closes in keeps its blade out unless the prey is out of reach (YautjaClan.MIDNIGHT).
        if (closesIn()) {
            return com.predator.common.gameplay.entity.living.yautja.caster.PlasmaCaster.isOutOfReach(target)
                ? firstCarried(true)
                : firstCarried(false);
        }

        if (distance >= RANGED_FROM) {
            return firstCarried(true);
        }

        if (distance <= MELEE_WITHIN) {
            return firstCarried(false);
        }

        return null;
    }

    /** {@return the first ranged (or melee) weapon in hand or rack; a bow counts only with its arrows} */
    private @Nullable Item firstCarried(boolean ranged) {
        if (isWeapon(getMainHandItem(), ranged)) {
            return getMainHandItem().getItem();
        }

        for (var slot = 0; slot < inventory.getSize(); slot++) {
            var stack = inventory.getItemStack(slot);

            if (isWeapon(stack, ranged)) {
                return stack.getItem();
            }
        }

        return null;
    }

    private boolean isWeapon(ItemStack stack, boolean ranged) {
        if (stack.isEmpty()) {
            return false;
        }

        var item = stack.getItem();

        if (ranged) {
            // The veritanium bow needs arrows; without them it is not a ranged option.
            if (item == PredatorItems.VERITANIUM_BOW.get()) {
                return hasAmmo(net.minecraft.world.item.Items.ARROW) || hasAmmo(PredatorItems.VERITANIUM_ARROW.get());
            }

            return item == PredatorItems.PLASMA_BOW.get() || item == PredatorItems.SHURIKEN.get() || item == PredatorItems.SMART_DISC.get();
        }

        return item instanceof SwordItem || item instanceof AxeItem || item instanceof CombiStickItem;
        // The plasma sword is a SwordItem, so it counts as melee here.
    }

    /** {@return the weapon that answers what the target is holding, or null when nothing needs matching} */
    private @Nullable Item weaponMatching(@Nullable LivingEntity target) {
        if (target == null) {
            return null;
        }

        var held = target.getMainHandItem().getItem();

        if (held instanceof AxeItem) {
            return PredatorItems.VERITANIUM_AXE.get();
        }

        if (held instanceof SwordItem) {
            return PredatorItems.VERITANIUM_SWORD.get();
        }

        // A spear answers a spear (a trident or a combi stick taken off a yautja).
        if (held instanceof TridentItem || held instanceof CombiStickItem) {
            return PredatorItems.COMBI_STICK.get();
        }

        // And it answers a bow: the combi stick is the one weapon it can throw back at an archer.
        if (held instanceof BowItem || held instanceof CrossbowItem) {
            return PredatorItems.COMBI_STICK.get();
        }

        return null;
    }

    // -----------------------------------------------------------------------------------------------------------
    // Crawling
    // -----------------------------------------------------------------------------------------------------------

    /**
     * Whether the navigator wants this yautja on its belly. Synced: the client cannot tell crawling from standing in a
     * low space, and needs the right clip and hitbox.
     */
    private static final EntityDataAccessor<Boolean> DATA_CRAWLING =
        SynchedEntityData.defineId(Yautja.class, EntityDataSerializers.BOOLEAN);

    /**
     * True during the short hop over a one-block overhang. Synced only so the client plays the fast climb clip; the
     * vault itself is server-side.
     */
    private static final EntityDataAccessor<Boolean> DATA_CLIMB_VAULTING =
        SynchedEntityData.defineId(Yautja.class, EntityDataSerializers.BOOLEAN);

    /** True while clinging under a one-block lip. Synced because it changes the hitbox and the pose on the client. */
    private static final EntityDataAccessor<Boolean> DATA_CLIMB_HANGING =
        SynchedEntityData.defineId(Yautja.class, EntityDataSerializers.BOOLEAN);

    /**
     * True while it climbs at chase speed (it has a target). Synced because the target itself is server-only, and the
     * client needs it to pick the fast climb clip.
     */
    private static final EntityDataAccessor<Boolean> DATA_CLIMB_FAST =
        SynchedEntityData.defineId(Yautja.class, EntityDataSerializers.BOOLEAN);

    /** Bumped per dodge so tracking clients play the roll; a counter, so two rolls in a row both fire. */
    private static final EntityDataAccessor<Byte> DATA_DODGE_SEQUENCE =
        SynchedEntityData.defineId(Yautja.class, EntityDataSerializers.BYTE);

    /** Which evade clip the last bump of DATA_DODGE_SEQUENCE plays. See YautjaEvadeClip. */
    private static final EntityDataAccessor<Byte> DATA_EVADE_CLIP =
        SynchedEntityData.defineId(Yautja.class, EntityDataSerializers.BYTE);

    /**
     * Whether this yautja is a Hunter - the boss-grade variant sent after a player by the hunt (it takes 10% less
     * damage). Synced for the client.
     */
    private static final EntityDataAccessor<Boolean> DATA_HUNTER =
        SynchedEntityData.defineId(Yautja.class, EntityDataSerializers.BOOLEAN);

    /** Bumped once per roar so tracking clients play it; a counter, since a boolean already true is no change. */
    private static final EntityDataAccessor<Byte> DATA_ROAR_SEQUENCE =
        SynchedEntityData.defineId(Yautja.class, EntityDataSerializers.BYTE);

    /**
     * Height while crawling, in blocks (standing is 2.48). Must fit the 1-block gap the pathfinder plans for
     * (CRAWL_HEIGHT in YautjaPathing), or the yautja plans paths it cannot walk.
     */
    private static final float CRAWL_HEIGHT = 0.9F;

    /**
     * Fixed standing height that the climb checks measure against, not getBbHeight(): the box shrinks when the yautja
     * ducks or hangs, and live height would make the checks oscillate. Must match the entity type's sized(...) height.
     */
    public static final double STANDING_HEIGHT = 2.48;

    /**
     * The tick the current roar ends (set on the server and, from the synced counter, on clients), and the tick the
     * next one is allowed (server).
     */
    private int roarUntilTick;

    private int nextRoarTick;

    /** Client-side: the last roar stamp played, so each roar fires exactly once. */
    private byte lastDispatchedRoar;

    /** True while the roar clip should own the body. */
    public boolean isRoaring() {
        return tickCount < roarUntilTick;
    }

    /**
     * {@return whether this yautja's standing body would collide with anything} Tested at standing height, not the
     * current one, so a crouched yautja does not stand back up into the ceiling.
     */
    private boolean isHeadObstructed() {
        // The whole standing hitbox, not one block above the centre: a single block misses one-high tunnels and the
        // back of
        // the body still under the roof. Deflated a hair so resting on the floor does not count.
        var halfWidth = getBbWidth() / 2.0D;
        var standing = new net.minecraft.world.phys.AABB(
            getX() - halfWidth,
            getY(),
            getZ() - halfWidth,
            getX() + halfWidth,
            getY() + STANDING_HEIGHT,
            getZ() + halfWidth
        ).deflate(1.0E-5D);

        return !level().noCollision(this, standing);
    }

    // -----------------------------------------------------------------------------------------------------------
    // Fire
    // -----------------------------------------------------------------------------------------------------------

    /**
     * Ticks of continuous fire exposure before it takes any fire damage. Exposure resets after
     * {@value #FIRE_EXPOSURE_RESET_TICKS} ticks without a fire hit, so it steps through flame unharmed; counted in
     * ticks, not hits, so lava does not reach it faster.
     */
    private static final int FIRE_GRACE_TICKS = 60;

    /** The fire damage that gets through (80% resistance): sustained fire still kills, five times slower. */
    private static final float FIRE_DAMAGE_MULTIPLIER = 0.2F;

    /** Ticks without a fire hit before the grace resets. Two seconds, so walking through a fire line does not stack. */
    private static final int FIRE_EXPOSURE_RESET_TICKS = 40;

    private int fireExposureTicks;

    private int lastFireDamageTick = Integer.MIN_VALUE / 2;

    /**
     * Never catches fire: every ignition source routes through here. Not {@code fireImmune()}, which would also zero
     * fire damage; prolonged fire must still hurt.
     */
    @Override
    public void setRemainingFireTicks(int ticks) {
        super.setRemainingFireTicks(0);
    }

    /**
     * Caliber resistances, as the fraction that gets through (small: 75% resisted = 0.25). Shell and "other" have no
     * resistance set.
     */
    private static final float SMALL_CALIBER_TAKEN = 0.25F;

    private static final float MEDIUM_CALIBER_TAKEN = 0.35F;

    private static final float HEAVY_CALIBER_TAKEN = 0.60F;

    private static final float CASELESS_CALIBER_TAKEN = 0.50F;

    /** Extra reduction for drum-fed weapons, on top of their caliber. */
    private static final float DRUM_EXTRA_RESISTANCE = 0.20F;

    /**
     * Baseline share of hits the armour deflects outright (melee and arrows included). Not used: the live value is per
     * tier, {@link YautjaTier#deflectChance()}.
     */
    private static final float BASE_DEFLECT_CHANCE = 0.10F;

    /** Close-quarters bonus: melee only, a bow does not get it. */
    private static final float MELEE_DAMAGE_BONUS = 1.10F;

    /**
     * The yautja's own hit window. avp_human zeroes {@code invulnerableTime} before every gun hit, so without this
     * high-rate guns would bypass any window while melee does not. Two ticks caps fire at 10 hits a second; weapons
     * firing every 2 ticks or slower are unaffected. The shotgun's pellets all resolve in one tick, so only the first
     * lands.
     */
    private static final int HURT_COOLDOWN_TICKS = 2;

    /** Server-side: the tick this yautja last actually took damage. */
    private int lastHurtTick = Integer.MIN_VALUE / 2;

    /**
     * The tier's armour is the whole armour: worn plates would otherwise add their own modifiers on top (a Blooded read
     * 30) and hit vanilla's 80% cap against most guns. The plates are a costume priced into the tier, so both
     * absorption and the displayed value read the tier only.
     */
    @Override
    protected float getDamageAfterArmorAbsorb(@NotNull DamageSource source, float amount) {
        // BLib's armour-only bypass (the ravager's claws) too: this override replaces LivingEntity's, so
        // MixinLivingEntity_BypassesArmorOnly never reaches a yautja.
        if (
            source.is(DamageTypeTags.BYPASSES_ARMOR)
                || source.is(com.blib.api.common.tag.v1.BLibDamageTypeTags.BYPASSES_ARMOR_ONLY)
        ) {
            return amount;
        }

        // Veritanium arrows bypass armour, tier armour included. This override replaces LivingEntity's, so
        // MixinLivingEntity_VeritaniumArrowArmor never reaches a yautja; the check is repeated here.
        if (source.getDirectEntity() instanceof com.predator.common.gameplay.entity.projectile.VeritaniumArrowEntity) {
            return amount;
        }

        var tier = getTier();
        var hunter = isHunter();
        // The attacker's armour penetration (avp_human's gene), which reaches vanilla armour through a mixin this
        // override also skips.
        var defence = huntDefenceScale() * championScale() * com.blib.api.common.entity.v1.BLibArmorPenetration.armorKept(source);

        // A plasma caster bolt bypasses 80% of armour and ignores toughness, tier armour included. This override
        // replaces
        // LivingEntity's, so MixinLivingEntity_PlasmaArmor never reaches a yautja.
        if (source.getDirectEntity() instanceof com.predator.common.gameplay.entity.projectile.PlasmaBoltProjectile) {
            return CombatRules.getDamageAfterAbsorb(this, amount, source, (float) (tier.armor(hunter) * defence) * 0.2F, 0.0F);
        }

        return CombatRules.getDamageAfterAbsorb(
            this,
            amount,
            source,
            (float) (tier.armor(hunter) * defence),
            (float) (tier.toughness(hunter) * defence)
        );
    }

    @Override
    public int getArmorValue() {
        return (int) Math.round(getTier().armor(isHunter()) * huntDefenceScale() * championScale());
    }

    /**
     * The mask is the yautja's breather: while it is on, the space mods' oxygen damage (Ad Astra and Stellaris
     * {@code <mod>:oxygen}, matched by key so neither is a dependency) and drowning are refused;
     * {@link #canBreatheUnderwater} keeps the air bar full. Once the mask breaks ({@link #checkMask}) it suffocates
     * like anything else. The yautja mob only: a player wearing the mask gets no air from it. Heat, cold, acid rain and
     * radiation are handled by entity tags.
     */
    @Override
    public boolean isInvulnerableTo(@NotNull DamageSource source) {
        if (hasMask() && source.typeHolder().unwrapKey().map(MASK_BREATHING_DAMAGE_TYPES::contains).orElse(false)) {
            return true;
        }

        return super.isInvulnerableTo(source);
    }

    /**
     * With the mask on, air never drains, so drowning never starts. {@code canBreatheUnderwater()} is final, so this
     * hooks one step down; returning the air unchanged makes both vanilla and NeoForge's onLivingBreathe consume
     * nothing.
     */
    @Override
    protected int decreaseAirSupply(int currentAir) {
        return hasMask() ? currentAir : super.decreaseAirSupply(currentAir);
    }

    /** Every "no air" damage type the mask answers: vanilla drowning plus the two space mods' suffocation, by key. */
    private static final java.util.Set<net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType>> MASK_BREATHING_DAMAGE_TYPES =
        java.util.Set.of(
            net.minecraft.world.damagesource.DamageTypes.DROWN,
            net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.registries.Registries.DAMAGE_TYPE,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ad_astra", "oxygen")
            ),
            net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.registries.Registries.DAMAGE_TYPE,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("stellaris", "oxygen")
            )
        );

    @Override
    public boolean hurt(@NotNull DamageSource source, float amount) {
        // A player who strikes a yautja stays its prey for a while, longer than vanilla's 5-second last-attacker
        // memory. See
        // YautjaProvocation.
        if (!level().isClientSide && source.getEntity() instanceof Player striker && !striker.isCreative() && !striker.isSpectator()) {
            com.predator.common.gameplay.entity.living.yautja.YautjaProvocation.struckBy(this, striker);
            // Who started the fight, for running away (clan reputation).
            com.predator.common.gameplay.clan.ClanRepFlee.struckBy(this, striker);
        }

        // Nothing here may refuse a kill: /kill and the void bypass invulnerability, so they skip dodge, cooldown,
        // deflect,
        // caliber and the fire rule and go straight to vanilla.
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            bypassingDamage = true;

            try {
                return super.hurt(source, amount);
            } finally {
                bypassingDamage = false;
            }
        }

        // Who is hitting it, for "outnumbered" (YautjaThreatAssessment) - every swing that reaches it, landed or not.
        if (!level().isClientSide && source.getEntity() instanceof LivingEntity attacker && attacker != this) {
            recentAttackers.put(attacker.getUUID(), tickCount);
        }

        // Refused outright (see isInvulnerableTo) - vanilla would refuse it inside super.hurt anyway, but not before
        // the dodge and deflect below had rolled and played their sounds for a hit that was never going to land.
        if (isInvulnerableTo(source)) {
            return false;
        }

        // Order matters: dodge first (an explosion is one hit, so the hurt window cannot answer it), then the hurt
        // window,
        // deflect, caliber and fire. Mid-dodge it takes no damage, except a blast still hurts a little and anything
        // that
        // bypasses invulnerability still lands.
        if (!level().isClientSide && isEvadeImmune() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (source.is(DamageTypeTags.IS_EXPLOSION)) {
                lastHurtTick = tickCount;
                return super.hurt(source, amount * YautjaDodge.EXPLOSION_DAMAGE_TAKEN);
            }

            return false;
        }

        if (
            !level().isClientSide && YautjaDodge.isDodgeable(this, source)
                && !com.predator.common.gameplay.net.PredatorNet.isNetted(this)
                // Heavy hits (12+ raw, or any blast) get the roll, lighter ones the sidestep.
                && tryDodge(YautjaDodge.threatFrom(source, this), !YautjaDodge.isHeavy(source, amount))
        ) {
            if (source.is(DamageTypeTags.IS_EXPLOSION)) {
                // Rolled clear of the blast but still inside it: 60% absorbed.
                lastHurtTick = tickCount;

                return super.hurt(source, amount * YautjaDodge.EXPLOSION_DAMAGE_TAKEN);
            }

            // Melee and ranged hits are negated outright; a blast radius cannot be sidestepped.
            return false;
        }

        if (!level().isClientSide && isRapidFollowUp(source)) {
            return false;
        }

        if (!level().isClientSide && random.nextFloat() < getTier().deflectChance()) {
            playSound(SoundEvents.SHIELD_BLOCK, 0.8F, 1.4F);

            return false;
        }

        // Melee gets a 10% close-quarters bonus (not arrows). Third-party gunfire (TACZ, Point Blank) is scaled to
        // match
        // avp_human's guns with a per-second budget and floor, behind the gunBalancing rule (GunDamageParity); after
        // the
        // dodge, window and deflect so only landed hits spend the budget. A no-op without either mod.
        var gunParity = com.predator.compatibility.guns.GunDamageParity.damageMultiplier(this, source, amount);
        // The clan's damage taken applies last (the Midnight Clan takes 15% less).
        var scaled = amount * gunParity * caliberMultiplier(source) * meleeBonus(source) * hunterResistance() * adrenalineResistance()
            * com.predator.common.gameplay.clan.YautjaClan.ofYautja(this).damageTaken();

        if (!source.is(DamageTypeTags.IS_FIRE)) {
            var taken = super.hurt(source, scaled);

            if (taken) {
                lastHurtTick = tickCount;
                recordRecentDamage(scaled);
            }

            return taken;
        }

        var sinceLastFire = tickCount - lastFireDamageTick;

        // A new exposure starts at 0. Adding the gap since the last one (huge on the first ever hit) used to jump
        // straight past the grace window, so it never applied.
        fireExposureTicks = sinceLastFire > FIRE_EXPOSURE_RESET_TICKS ? 0 : fireExposureTicks + sinceLastFire;
        lastFireDamageTick = tickCount;

        if (fireExposureTicks < FIRE_GRACE_TICKS) {
            return false;
        }

        return super.hurt(source, scaled * FIRE_DAMAGE_MULTIPLIER);
    }

    /** {@return the hunter's flat extra reduction, or 1 for an ordinary yautja} */
    private float hunterResistance() {
        return isHunter() ? HUNTER_DAMAGE_TAKEN : 1.0F;
    }

    /**
     * {@return the multiplier the adrenaline rush applies to incoming damage} Attributes have no "resistance", so the
     * rush's damage reduction is applied here, alongside the hunter and caliber multipliers.
     */
    private float adrenalineResistance() {
        return hasEffect(PredatorMobEffects.getAdrenalineRushHolder())
            ? 1.0F - AdrenalineRushEffect.DAMAGE_RESISTANCE
            : 1.0F;
    }

    /**
     * {@return the reward for fighting a yautja up close} A player attack with a direct attacker: swords, axes and
     * fists, not bows or Point Blank rounds.
     */
    private float meleeBonus(DamageSource source) {
        // A Point Blank round hurts with plain player_attack from the shooter, so it looks like a sword swing.
        var melee = source.is(DamageTypeTags.IS_PLAYER_ATTACK)
            && source.getDirectEntity() == source.getEntity()
            && !com.predator.compatibility.guns.GunDamageParity.isThirdPartyGunfire(this, source);

        return melee ? MELEE_DAMAGE_BONUS : 1.0F;
    }

    /**
     * {@return whether this gun feeds from a drum} The smartgun's {@code drum_cartridge} is caseless and Old Painless's
     * {@code drum_cannister} is medium (GunCalibers.of); both are the highest rate-of-fire guns, hence their own rule.
     */
    private static boolean isDrumFed(String gun) {
        return "old_painless".equals(gun) || "m56_smartgun".equals(gun);
    }

    /**
     * {@return the fraction of a gun's damage that gets through this hide} Keyed on the shooter's gun registry path,
     * since avp_human is optional ({@code modCompileOnly}). Only avp_human guns reach here; arrows and melee do not.
     */
    private float caliberMultiplier(DamageSource source) {
        // Read the shooter's gun, not the damage source's weapon: avp_human builds bullet damage with no weapon item.
        // Hitscan
        // resolves in the firing tick, so the gun in hand is the one that fired.
        if (!(source.getEntity() instanceof LivingEntity shooter)) {
            return 1.0F;
        }

        var key = BuiltInRegistries.ITEM.getKey(shooter.getMainHandItem().getItem());

        if (!"avp_human".equals(key.getNamespace())) {
            return 1.0F;
        }

        // Caliber per gun. Shotguns and the rocket launcher are absent on purpose and take full damage.
        var caliber = switch (key.getPath()) {
            case "m88mod4_combat_pistol", "f903we_rifle" -> SMALL_CALIBER_TAKEN;
            case "m4ra_battle_rifle", "old_painless" -> MEDIUM_CALIBER_TAKEN;
            case "m42a3_sniper_rifle" -> HEAVY_CALIBER_TAKEN;
            case "m41a_pulse_rifle", "m56_smartgun" -> CASELESS_CALIBER_TAKEN;
            default -> 1.0F;
        };

        // Drum-fed guns take a second cut on top of their caliber: caliber cannot capture their sustained rate of fire
        // (Old Painless shares MEDIUM with the M4RA at four times its dps).
        return isDrumFed(key.getPath()) ? caliber * (1.0F - DRUM_EXTRA_RESISTANCE) : caliber;
    }

    /**
     * {@return whether this hit lands inside the yautja's own hit window} Kept here rather than in
     * {@code invulnerableTime}, which avp_human zeroes before every gun hit. Never applies to sources that bypass
     * invulnerability.
     */
    private boolean isRapidFollowUp(DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }

        return tickCount - lastHurtTick < HURT_COOLDOWN_TICKS;
    }

    public boolean isCrawling() {
        return entityData.get(DATA_CRAWLING);
    }

    /** refreshDimensions on change only; it redoes collision work. */
    public void setCrawling(boolean crawling) {
        if (entityData.get(DATA_CRAWLING) == crawling) {
            return;
        }

        entityData.set(DATA_CRAWLING, crawling);
        refreshDimensions();
    }

    /**
     * Called whenever the hitbox is rebuilt, including on the client after the synced flag arrives, so the client box
     * matches what is drawn.
     */
    @Override
    public @NotNull EntityDimensions getDefaultDimensions(@NotNull Pose pose) {
        var dimensions = super.getDefaultDimensions(pose);

        if (isCrawling()) {
            return EntityDimensions.scalable(dimensions.width(), CRAWL_HEIGHT);
        }

        // Hanging is checked after crawling, so a yautja that is somehow both keeps the smaller box.
        return isClimbHanging() ? EntityDimensions.scalable(dimensions.width(), HANGING_HEIGHT) : dimensions;
    }

    // -----------------------------------------------------------------------------------------------------------
    // Climbing and airtime
    // -----------------------------------------------------------------------------------------------------------

    private int climbLostContactTicks;

    /** Server tick before which it may not grab a wall again. See YautjaClimb.REATTACH_COOLDOWN_TICKS. */
    private int nextClimbAttachTick;

    public int getNextClimbAttachTick() {
        return nextClimbAttachTick;
    }

    public void setClimbAttachCooldown(int ticks) {
        this.nextClimbAttachTick = tickCount + ticks;
    }

    /** Consecutive ticks off the ground. Drives the jump clip, and is cheaper than watching velocity. */
    private int airborneTicks;

    private int ticksSinceLanding = Integer.MAX_VALUE;

    public boolean isClimbing() {
        return entityData.get(DATA_CLIMBING);
    }

    public void setClimbing(boolean climbing) {
        entityData.set(DATA_CLIMBING, climbing);

        if (!climbing) {
            climbLostContactTicks = 0;
            setClimbHanging(false);
            setClimbFast(false);
        }
    }

    /** Server-side countdown for the overhang vault. */
    private int climbVaultTicks;

    /** Consecutive climbing ticks with no upward progress. See YautjaClimb's stall backstop. */
    private int climbStallTicks;

    /**
     * Height while hanging under a lip: enough to get the head out of the block overhead; the animator's tilt does the
     * rest.
     */
    private static final float HANGING_HEIGHT = 1.5F;

    /**
     * Blocks. How far out an inbound threat is noticed - a live explosive (rockets, grenades, nukes, TNT) or another
     * yautja's capture net.
     */
    private static final double THREAT_WATCH_RADIUS = 8.0;

    private int dodgeUntilTick;

    private int nextDodgeTick;

    private byte lastDispatchedDodge;

    /** What gets through a Hunter's extra hide: 10% less from every damage source. */
    private static final float HUNTER_DAMAGE_TAKEN = 0.90F;

    public boolean isHunter() {
        return entityData.get(DATA_HUNTER);
    }

    public void setHunter(boolean hunter) {
        entityData.set(DATA_HUNTER, hunter);

        // There are no Unblooded Hunters: an Unblooded made a Hunter is raised to Youngblood first.
        if (hunter && getTier() == YautjaTier.UNBLOODED) {
            setTier(YautjaTier.YOUNGBLOOD);
        }

        // The Hunter bonus is baked into the attributes, so promoting one rewrites them.
        applyTierAttributes();
        setHealth(getMaxHealth());
    }

    public boolean isDodging() {
        return tickCount < dodgeUntilTick;
    }

    /**
     * {@return whether the roll fired} Server-side and cooldown-gated in one place, so the melee and rocket paths
     * cannot both spend the same dodge.
     */
    public boolean tryDodge(net.minecraft.world.entity.Entity threat) {
        return tryDodge(threat, false);
    }

    /**
     * {@return whether it dodged} {@code sidestep}: true for a melee or ranged hit (dodge.left/right), false for a
     * blast, an inbound rocket or a net (evade.roll). One cooldown covers all of them.
     */
    public boolean tryDodge(net.minecraft.world.entity.Entity threat, boolean sidestep) {
        if (level().isClientSide || tickCount < nextDodgeTick || isClimbing()) {
            return false;
        }

        // The Midnight Clan's dodge takes longer to come back.
        nextDodgeTick = tickCount + Math.round(
            YautjaDodge.rollCooldown(random) * com.predator.common.gameplay.clan.YautjaClan.ofYautja(this).dodgeCooldownScale()
        );

        if (sidestep) {
            startEvade(YautjaDodge.sidestep(this, threat), true);
        } else {
            startEvade(com.predator.common.gameplay.entity.living.yautja.animation.YautjaEvadeClip.ROLL, true);
            YautjaDodge.roll(this, threat);
        }

        return true;
    }

    /**
     * Plays an evade clip and holds the body for its length. Server side; tracking clients play it from the synced id
     * and set the same hold (dispatchDodgeAnimation). Moves nothing - the caller moves the yautja.
     */
    public void startEvade(com.predator.common.gameplay.entity.living.yautja.animation.YautjaEvadeClip clip) {
        startEvade(clip, false);
    }

    /**
     * {@code immune}: whether it takes no damage while the clip plays - for the sidestep, the roll and the backward
     * dash, not the weave's hops or the lunge. See {@link #isEvadeImmune}.
     */
    public void startEvade(com.predator.common.gameplay.entity.living.yautja.animation.YautjaEvadeClip clip, boolean immune) {
        if (level().isClientSide) {
            return;
        }

        if (immune) {
            evadeImmuneUntilTick = tickCount + clip.ticks();
        }

        dodgeUntilTick = tickCount + clip.ticks();
        entityData.set(DATA_EVADE_CLIP, clip.id());
        entityData.set(DATA_DODGE_SEQUENCE, (byte) (entityData.get(DATA_DODGE_SEQUENCE) + 1));
    }

    /** Server: until this tick a dodge makes it untouchable (startEvade with immune). */
    private int evadeImmuneUntilTick;

    /** {@return whether it is mid-dodge and so takes no damage} */
    public boolean isEvadeImmune() {
        return tickCount < evadeImmuneUntilTick;
    }

    // ---------------------------------------------------------------- the lunge (see YautjaLungeGoal)

    private int nextLungeTick;

    public int getNextLungeTick() {
        return nextLungeTick;
    }

    public void setLungeCooldown(int ticks) {
        this.nextLungeTick = tickCount + ticks;
    }

    public boolean isClimbHanging() {
        return entityData.get(DATA_CLIMB_HANGING);
    }

    public void setClimbHanging(boolean hanging) {
        if (entityData.get(DATA_CLIMB_HANGING) == hanging) {
            return;
        }

        entityData.set(DATA_CLIMB_HANGING, hanging);
        refreshDimensions();
    }

    public boolean isClimbVaulting() {
        return entityData.get(DATA_CLIMB_VAULTING);
    }

    /** {@return whether it is climbing at chase speed} Synced, so the client can read it. */
    public boolean isClimbFast() {
        return entityData.get(DATA_CLIMB_FAST);
    }

    public void setClimbFast(boolean fast) {
        if (entityData.get(DATA_CLIMB_FAST) != fast) {
            entityData.set(DATA_CLIMB_FAST, fast);
        }
    }

    public int getClimbStallTicks() {
        return climbStallTicks;
    }

    public void setClimbStallTicks(int ticks) {
        this.climbStallTicks = ticks;
    }

    public int getClimbVaultTicks() {
        return climbVaultTicks;
    }

    public void setClimbVaultTicks(int ticks) {
        this.climbVaultTicks = ticks;

        var vaulting = ticks > 0;

        if (entityData.get(DATA_CLIMB_VAULTING) != vaulting) {
            entityData.set(DATA_CLIMB_VAULTING, vaulting);
        }
    }

    public int getClimbLostContactTicks() {
        return climbLostContactTicks;
    }

    public void setClimbLostContactTicks(int ticks) {
        this.climbLostContactTicks = ticks;
    }

    public int getAirborneTicks() {
        return airborneTicks;
    }

    public int getTicksSinceLanding() {
        return ticksSinceLanding;
    }

    /**
     * Stops a climb ending in fall damage; the only part of vanilla's climbable logic still used. Climb physics are in
     * {@link #travel}, since {@code handleOnClimbable} hardcodes one ascent speed.
     */
    @Override
    public boolean onClimbable() {
        return isClimbing() || super.onClimbable();
    }

    /** Server tick before which it will not leap again, so one beside a lake does not pogo. */
    private int nextLeapTick;

    // ---------------------------------------------------------------- evasion (see YautjaFallBackGoal)

    private int nextFallBackTick;

    private int nextAdrenalineTick;

    /** How long something that hit the yautja still counts as fighting it. */
    public static final int RECENT_ATTACKER_TICKS = 100;

    /** Who hit it, and when (tick). Server side, not saved. */
    private final java.util.Map<java.util.UUID, Integer> recentAttackers = new java.util.HashMap<>();

    /**
     * {@return whether {@code entity} hit this yautja in the last {@link #RECENT_ATTACKER_TICKS}} Prunes as it goes.
     */
    public boolean wasRecentlyAttackedBy(LivingEntity entity) {
        recentAttackers.values().removeIf(tick -> tickCount - tick > RECENT_ATTACKER_TICKS || tick > tickCount);

        var tick = recentAttackers.get(entity.getUUID());

        return tick != null;
    }

    /** While the tick count is below this, MOVE_TO_TARGET is suppressed so the ranged goals get their shot. */
    private int rangedHoldUntil;

    /** Damage taken inside the burst window, decayed each tick - the "losing health quickly" reading. */
    private float recentDamage;

    private int recentDamageTick = Integer.MIN_VALUE / 2;

    public int getNextFallBackTick() {
        return nextFallBackTick;
    }

    public void setFallBackCooldown(int ticks) {
        this.nextFallBackTick = tickCount + ticks;
    }

    public int getNextAdrenalineTick() {
        return nextAdrenalineTick;
    }

    public void setAdrenalineCooldown(int ticks) {
        this.nextAdrenalineTick = tickCount + ticks;
    }

    public void setRangedHoldUntil(int tick) {
        this.rangedHoldUntil = tick;
    }

    /**
     * {@return whether the main hand holds a weapon it fights with at range} The same test the weapon swap uses, so a
     * veritanium bow with no arrows is not one. Read by YautjaSkirmish.
     */
    public boolean isRangedWeaponInHand() {
        return isWeapon(getMainHandItem(), true);
    }

    /** {@return whether the fall-back leap is holding it at range right now} Read by YautjaCombat.MOVE_TO_TARGET. */
    public boolean isHoldingRange() {
        return tickCount < rangedHoldUntil;
    }

    /** {@return damage taken within the last {@code YautjaThreatAssessment.BURST_WINDOW_TICKS} ticks} */
    public float getRecentDamage() {
        return recentDamage;
    }

    /** A window, not a total: decayed every tick so chip damage never adds up to a trigger. Called from hurt(). */
    private void recordRecentDamage(float amount) {
        if (tickCount - recentDamageTick > YautjaThreatAssessment.BURST_WINDOW_TICKS) {
            recentDamage = 0.0F;
        }

        recentDamage += amount;
        recentDamageTick = tickCount;
    }

    public int getNextLeapTick() {
        return nextLeapTick;
    }

    public void setLeapCooldown(int ticks) {
        this.nextLeapTick = tickCount + ticks;
    }

    public int getRestUntilTick() {
        return restUntilTick;
    }

    public void restFor(int ticks) {
        this.restUntilTick = tickCount + ticks;
    }

    // -----------------------------------------------------------------------------------------------------------
    // Attack animations
    // -----------------------------------------------------------------------------------------------------------

    /**
     * Bits of DATA_ATTACK_ANIMATION that carry the clip (up to 32); the other three are the sequence. If the enum
     * passes 32 values this must grow - see the check in playAttackAnimation.
     */
    private static final int ATTACK_CLIP_BITS = 5;

    private static final int ATTACK_CLIP_MASK = (1 << ATTACK_CLIP_BITS) - 1;

    /** Server-side: which step of the slash/slash/stab/bare combo comes next. */
    private int meleeComboStep;

    /**
     * Its own counter, separate from the melee combo, so drawing a combi stick mid-combo starts the spear from its
     * first step.
     */
    private int spearComboStep;

    /** Client-side: the combi stick state last seen, so open and close fire once on the transition. */
    private CombiStickState lastSpearState = CombiStickState.COLLAPSED;

    /** Client-side: the last stamped value played, so each attack fires exactly once. */
    private byte lastDispatchedAttack;

    /** {@return the step this swing should use, and advances the combo} */
    public YautjaAttackAnimation nextMeleeStep() {
        return YautjaAttackAnimation.meleeStep(meleeComboStep++);
    }

    /** Where the battleaxe combo is up to. */
    private int battleaxeComboStep;

    public YautjaAttackAnimation nextBattleaxeStep() {
        return YautjaAttackAnimation.battleaxeStep(battleaxeComboStep++);
    }

    public YautjaAttackAnimation nextSpearStep() {
        return YautjaAttackAnimation.spearStep(spearComboStep++);
    }

    /** Server-side. Stamps an attack for every tracking client to play once. */
    public void playAttackAnimation(YautjaAttackAnimation animation) {
        if (level().isClientSide) {
            return;
        }

        // Fail loudly rather than send the wrong clip if the enum outgrows the field.
        if (animation.ordinal() > ATTACK_CLIP_MASK) {
            throw new IllegalStateException(
                "YautjaAttackAnimation." + animation + " (ordinal " + animation.ordinal() + ") does not fit in "
                    + ATTACK_CLIP_BITS + " bits — widen ATTACK_CLIP_BITS"
            );
        }

        var previous = entityData.get(DATA_ATTACK_ANIMATION);
        var sequence = (previous >> ATTACK_CLIP_BITS) + 1;

        entityData.set(DATA_ATTACK_ANIMATION, (byte) ((sequence << ATTACK_CLIP_BITS) | animation.ordinal()));
    }

    /**
     * Plays the yautja's half of the combi stick deploy and stow: the item plays {@code combi.open} on its own model,
     * the yautja {@code attack.spear.open} on its body, both driven by the state on the stack. Fired on the transition,
     * not every tick, or the clip would keep restarting.
     */
    private void dispatchSpearAnimations() {
        var held = getMainHandItem();
        var state = held.getItem() instanceof CombiStickItem
            ? CombiStickItem.stateOf(held)
            : CombiStickState.COLLAPSED;

        if (state == lastSpearState) {
            return;
        }

        var previous = lastSpearState;

        lastSpearState = state;

        if (state == CombiStickState.OPENING) {
            animationDispatcher.spearOpen();
        } else if (state == CombiStickState.COLLAPSED && previous != CombiStickState.COLLAPSED) {
            animationDispatcher.spearClose();
        }
    }

    private void dispatchDodgeAnimation() {
        var stamped = entityData.get(DATA_DODGE_SEQUENCE);

        // The first look only records the counter, so a yautja does not replay its last dodge when loaded in.
        if (!dodgeSequenceSeen) {
            dodgeSequenceSeen = true;
            lastDispatchedDodge = stamped;
            return;
        }

        if (stamped == lastDispatchedDodge) {
            return;
        }

        lastDispatchedDodge = stamped;

        var clip = com.predator.common.gameplay.entity.living.yautja.animation.YautjaEvadeClip.byId(entityData.get(DATA_EVADE_CLIP));

        if (clip == null) {
            clip = com.predator.common.gameplay.entity.living.yautja.animation.YautjaEvadeClip.ROLL;
        }

        // The client holds the body too: YautjaBodyState reads isDodging() here, and without the hold the roll's lift
        // flips it
        // to the jump clip.
        dodgeUntilTick = tickCount + clip.ticks();
        lastDispatchedBodyState = null;
        animationDispatcher.evade(clip);
    }

    /** Client: whether the dodge counter has been seen once, so the first sighting is not taken as a new dodge. */
    private boolean dodgeSequenceSeen;

    /**
     * Client: whether the roar and attack counters have been seen once. A client that starts tracking a yautja gets the
     * counters of its last roar and attack; without this it replayed them on its first tick.
     */
    private boolean actionSequencesSeen;

    private void dispatchRoarAnimation() {
        var stamped = entityData.get(DATA_ROAR_SEQUENCE);

        if (stamped == lastDispatchedRoar) {
            return;
        }

        lastDispatchedRoar = stamped;

        // First sight (walking into range, relogging): the stamp is an old roar, not a new one.
        if (!actionSequencesSeen) {
            return;
        }

        // Zero is the initial value, so a yautja that has never roared does not roar on load.
        if (stamped != 0) {
            // The client holds the body too, as the dodge does: YautjaBodyState reads isRoaring() here, and without
            // the hold a locomotion change cut the roar off, or the clip ended with nothing re-dispatched.
            roarUntilTick = tickCount + YautjaRoar.ROAR_TICKS;
            lastDispatchedBodyState = null;
            animationDispatcher.roar();
        }
    }

    /** Kinds for stampBowAnimation. */
    public static final int BOW_READY = 1;

    public static final int BOW_PUTAWAY = 2;

    public static final int BOW_SHOOT = 3;

    private static final int BOW_STATE_MASK = 3;

    /** Server: records a bow clip for tracking clients. A lowering is only sent when the bow is raised. */
    public void stampBowAnimation(int kind) {
        if (level().isClientSide) {
            return;
        }

        var current = entityData.get(DATA_BOW_ANIMATION) & 0xFF;
        var state = current & BOW_STATE_MASK;
        var shots = current >> 2;

        if (kind == BOW_SHOOT) {
            shots = (shots + 1) & 0x3F;
        } else if (kind == BOW_READY) {
            if (state == BOW_READY) {
                return;
            }

            state = BOW_READY;
        } else if (kind == BOW_PUTAWAY) {
            if (state != BOW_READY) {
                return;
            }

            state = BOW_PUTAWAY;
        } else {
            return;
        }

        entityData.set(DATA_BOW_ANIMATION, (byte) ((shots << 2) | state));
    }

    /** Client-side: the last bow stamp played. */
    private byte lastDispatchedBow;

    private void dispatchBowAnimations() {
        var stamped = entityData.get(DATA_BOW_ANIMATION);

        if (stamped == lastDispatchedBow) {
            return;
        }

        var previous = lastDispatchedBow;

        lastDispatchedBow = stamped;

        var state = stamped & BOW_STATE_MASK;
        var stateChanged = state != (previous & BOW_STATE_MASK);

        // First sight: a raised bow is a held pose, so show it; old shots and lowerings are not replayed.
        if (!actionSequencesSeen) {
            if (state == BOW_READY) {
                animationDispatcher.bowReady();
            }

            return;
        }

        if (stateChanged) {
            if (state == BOW_READY) {
                animationDispatcher.bowReady();
            } else if (state == BOW_PUTAWAY) {
                animationDispatcher.bowPutaway();
            }
        }

        if (((stamped & 0xFF) >> 2) != ((previous & 0xFF) >> 2)) {
            animationDispatcher.bowShoot();
        }
    }

    private void dispatchAttackAnimations() {
        var stamped = entityData.get(DATA_ATTACK_ANIMATION);

        if (stamped == lastDispatchedAttack) {
            return;
        }

        lastDispatchedAttack = stamped;

        if (!actionSequencesSeen) {
            return;
        }

        var animation = YautjaAttackAnimation.byId(stamped & ATTACK_CLIP_MASK);

        if (animation != YautjaAttackAnimation.NONE) {
            // At the clip's own speed; the spear stab and throw are slowed so they can be read.
            YautjaAnimationDispatcher.playAttack(this, animation.clip(), animation.playbackSpeed());
        }
    }

    public int getLastMeleeAttackTick() {
        return lastMeleeAttackTick;
    }

    public void setLastMeleeAttackTick(int tick) {
        this.lastMeleeAttackTick = tick;
    }

    // -----------------------------------------------------------------------------------------------------------
    // Shoulder plasma caster
    // -----------------------------------------------------------------------------------------------------------

    public CasterState getCasterState() {
        return CasterState.byId(entityData.get(DATA_CASTER_STATE));
    }

    public void setCasterState(CasterState state) {
        entityData.set(DATA_CASTER_STATE, state.id());
    }

    public boolean isCasterDeployed() {
        return getCasterState().isDeployed();
    }

    public void setCasterAim(float yaw, float pitch) {
        entityData.set(DATA_CASTER_AIM_YAW, yaw);
        entityData.set(DATA_CASTER_AIM_PITCH, pitch);
    }

    public float getCasterAimYaw() {
        return entityData.get(DATA_CASTER_AIM_YAW);
    }

    public float getCasterAimPitch() {
        return entityData.get(DATA_CASTER_AIM_PITCH);
    }

    /**
     * Saved so a loaded yautja re-engages its cloak at once ({@link #readAdditionalSaveData}) instead of standing
     * exposed until YautjaCloakGoal re-engages; the tracking-start sync tells clients as they come into range.
     */
    private static final String CLOAK_TAG = "CloakActive";

    /**
     * The honor code: a landed melee blow drops the cloak through the same {@code onMeleeHit} window players get (2 s,
     * then it re-engages for free). A gameplay-layer reveal that no shader pack can break.
     */
    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        var landed = super.doHurtTarget(target);

        if (landed) {
            com.predator.common.gameplay.cloak.PredatorCloakManager.onMeleeHit(this);
        }

        return landed;
    }

    /** Yautja are rare, so they persist like queens instead of despawning when the player leaves. */
    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    private static final String DEBUG_WEAPON_LOCK_TAG = "DebugWeaponLocked";

    private static final String PLACED_MINES_TAG = "PlacedMines";

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Hunter", isHunter());
        tag.putBoolean("Disarmed", isDisarmed());

        if (huntedPlayer != null) {
            tag.putUUID("HuntedPlayer", huntedPlayer);
        }

        tag.putBoolean("HuntReturn", huntReturn);
        tag.putBoolean("HuntEscaped", huntEscaped);
        tag.putString(VARIANT_TAG, getVariant().serializedName());
        tag.putString(ARMOR_VARIANT_TAG, getArmorVariant().serializedName());
        tag.putString(TIER_TAG, getTier().serializedName());
        tag.putString(CLASS_TAG, getYautjaClass().serializedName());
        tag.putString(BODY_TAG, getBody().serializedName());
        tag.putBoolean(CLOAK_TAG, com.predator.common.gameplay.cloak.PredatorCloak.isCloaked(this));
        // With the registries: plain NBT could not write an enchanted item, which crashed the entity save.
        tag.put(NBT_INVENTORY, BLibInventory.saveNbt(inventory, registryAccess()));
        // Persisted so a test setup survives a reload.
        tag.putBoolean(DEBUG_WEAPON_LOCK_TAG, debugWeaponLocked);

        // Its mines, so a reload does not orphan them: the cap still counts them and its death still clears them.
        tag.putLongArray(PLACED_MINES_TAG, placedMines.stream().mapToLong(net.minecraft.core.BlockPos::asLong).toArray());
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        // The attributes are loaded by now: drop the golden apple's old absorption cap if an older save still has it.
        YautjaHealing.clearOldAbsorption(this);
        // Shackled once, disarmed for good (see disarm). Absent in older saves: armed.
        entityData.set(DATA_DISARMED, tag.getBoolean("Disarmed"));

        // Attribute bases are loaded from the save, so a new default step height never reaches an existing yautja.
        // Raise a
        // lower saved value to the current figure; a higher one (a command or another mod) is left alone.
        var stepHeight = getAttribute(Attributes.STEP_HEIGHT);

        if (stepHeight != null && stepHeight.getBaseValue() < STEP_HEIGHT) {
            stepHeight.setBaseValue(STEP_HEIGHT);
        }

        // The saved health, restored at the end: setHunter and the tier attributes heal to full, and a wounded yautja
        // must not
        // be healed by a chunk reload or relog.
        var savedHealth = tag.contains("Health", net.minecraft.nbt.Tag.TAG_ANY_NUMERIC) ? getHealth() : -1.0F;

        // Persisted, or a Hunter would demote itself on the first chunk reload.
        setHunter(tag.getBoolean("Hunter"));
        huntedPlayer = tag.hasUUID("HuntedPlayer") ? tag.getUUID("HuntedPlayer") : null;
        huntReturn = tag.getBoolean("HuntReturn");
        huntEscaped = tag.getBoolean("HuntEscaped");
        debugWeaponLocked = tag.getBoolean(DEBUG_WEAPON_LOCK_TAG);

        placedMines.clear();

        for (var packed : tag.getLongArray(PLACED_MINES_TAG)) {
            placedMines.add(net.minecraft.core.BlockPos.of(packed));
        }

        // Absent on very old saves; byName falls back to NORMAL, which is what they looked like.
        if (tag.contains(VARIANT_TAG)) {
            setVariant(YautjaVariant.byName(tag.getString(VARIANT_TAG)));

            // Persisted, or the armour set would change on every chunk reload.
            setArmorVariant(YautjaArmorVariant.byName(tag.getString(ARMOR_VARIANT_TAG)));

            // Straight to the data accessor, not setTier, which heals to full. Attributes are applied by the caller.
            entityData.set(DATA_TIER, YautjaTier.byName(tag.getString(TIER_TAG)).serializedName());

            // Absent on saves from before classes: those were all Jungle bodies (the default), and the class is taken
            // from the
            // saved tier.
            entityData.set(
                DATA_CLASS,
                (tag.contains(CLASS_TAG)
                    ? YautjaClass.byName(tag.getString(CLASS_TAG))
                    : YautjaClass.firstForTier(YautjaTier.byName(tag.getString(TIER_TAG)))).serializedName()
            );
            setBody(tag.contains(BODY_TAG) ? YautjaBody.byName(tag.getString(BODY_TAG)) : YautjaBody.JUNGLE);
            lookFromSave = true;
            applyTierAttributes();
        }

        if (tag.contains(NBT_INVENTORY)) {
            // The inventory is final and the codec returns a new one, so contents are copied across.
            com.just.core.functional.result.Result.<BLibInventory, net.minecraft.nbt.Tag>ok(
                BLibInventory.loadNbt(tag.get(NBT_INVENTORY), registryAccess())
            ).ifOk(loaded -> {
                // Each stack goes back in its saved slot, never merged; anything that no longer fits goes through the
                // normal add.
                inventory.restoreSlots(loaded);
            });
        }

        // Absent on older saves: they load uncloaked and the goal decides.
        if (tag.getBoolean(CLOAK_TAG)) {
            com.predator.common.gameplay.cloak.PredatorCloakManager.engage(this);
        }

        // The caster is not saved: a reloaded yautja has no fight, and a saved DEPLOYING state would stand it with its
        // gun up
        // at nothing.
        setCasterState(CasterState.STOWED);

        if (savedHealth > 0.0F) {
            setHealth(Math.min(savedHealth, getMaxHealth()));
        }

        // A spawn egg (or /summon) asked for a class. Last, after the inventory: the grenades depend on the tier and
        // would
        // otherwise be overwritten.
        if (tag.contains(SPAWN_CLASS_TAG) && YautjaClass.exists(tag.getString(SPAWN_CLASS_TAG)) && !level().isClientSide) {
            setClassAndRollLook(YautjaClass.byName(tag.getString(SPAWN_CLASS_TAG)));
            lookFromSave = true;
            applyTierAttributes();
            setHealth(getMaxHealth());

            // Dressed only if bare: a spawn egg or /summon already put the set on, but a monster spawner skips
            // finalizeSpawn.
            if (getItemBySlot(EquipmentSlot.CHEST).isEmpty()) {
                equipArmour();
            }

            rollLoadout();
        }
    }

    /**
     * 60 seconds of air, raised from vanilla's 15: the float goal no longer surfaces it mid-chase, so it can follow
     * prey underwater, yet one trapped below still drowns.
     */
    @Override
    public int getMaxAirSupply() {
        return 1200;
    }

    public static AttributeSupplier.Builder createYautjaAttributes() {
        var builder = Monster.createMonsterAttributes();

        // Defaults only: applyTierAttributes() overwrites every one per entity (this static supplier is shared and
        // knows no
        // tier). They are the default tier's values, so nothing reads a wrong value before the tier is applied.
        builder.add(Attributes.ARMOR, YautjaTier.DEFAULT.armor(false));
        builder.add(Attributes.ARMOR_TOUGHNESS, YautjaTier.DEFAULT.toughness(false));
        builder.add(Attributes.ATTACK_DAMAGE, YautjaTier.DEFAULT.damage(false));
        builder.add(Attributes.FOLLOW_RANGE, 35F);
        builder.add(Attributes.KNOCKBACK_RESISTANCE, YautjaTier.DEFAULT.knockbackResistance());
        builder.add(Attributes.MAX_HEALTH, YautjaTier.DEFAULT.health(false));
        // A strut 15% below a player's walk; the run is a modifier on top. See YautjaMovement.
        builder.add(Attributes.MOVEMENT_SPEED, YautjaMovement.WALK_SPEED);

        // 1.5, so slab-topped blocks and steps from slabs or paths are walked rather than jumped (MoveControl jumps any
        // waypoint above step height). Safe here: YautjaJump keys off gaps and YautjaClimb needs two blocks of wall.
        // Not
        // safe in avp_alien, where the crusher charge and chrysalis roll derive from step height.
        builder.add(Attributes.STEP_HEIGHT, STEP_HEIGHT);

        return builder;
    }

    /**
     * How long a yautja keeps a target it can no longer see. Raised from vanilla's 60 so a shut door is cover, not
     * safety: doHurtTarget does not check line of sight, so it can still attack through one. Acquiring a target still
     * needs sight ({@code mustSee = true}).
     */
    private static final int DOOR_PERSISTENCE_TICKS = 200;

    /** Step height in blocks. See createAttributes and readAdditionalSaveData. */
    public static final double STEP_HEIGHT = 1.5;

    @Override
    protected void registerGoals() {
        // Only with no target: FloatGoal pushes toward the surface every tick in deep water, which would fight BLib's
        // vertical swim when it dives after prey. Idle, it still surfaces.
        goalSelector.addGoal(0, new FloatGoal(this) {

            @Override
            public boolean canUse() {
                return getTarget() == null && super.canUse();
            }
        });
        // No vanilla chase or stroll goals: they steer through getNavigation(), which the BLib pathfinder replaces.
        // Movement
        // and combat belong to the GOAP graph (YautjaGOAP); anything added here that uses getNavigation() fights the
        // navigator.

        // Priority 1, above every weapon goal: the fall-back leap interrupts whatever it is doing and holds MOVE so the
        // walk
        // cannot fight it.
        goalSelector.addGoal(1, new YautjaFallBackGoal(this));

        // The dodge.forward lunge onto a target 5-10 blocks away. The fall-back at priority 1 outranks it, so it never
        // lunges
        // into a crowd it is backing away from.
        goalSelector.addGoal(2, new com.predator.common.gameplay.entity.living.yautja.goal.YautjaLungeGoal(this));

        // No goal flags, so the caster fires on its own target while the yautja fights something else.
        goalSelector.addGoal(
            2,
            new com.predator.common.gameplay.entity.living.yautja.goal.YautjaGatedGoal(
                new YautjaPlasmaCasterGoal(this),
                this::mayUseRangedCaster,
                this::putCasterAway
            )
        );

        // Also flagless. A dart leaving the bracer must not interrupt the swim GOAP is driving.
        goalSelector.addGoal(
            2,
            new com.predator.common.gameplay.entity.living.yautja.goal.YautjaGatedGoal(
                new YautjaDartGoal(this),
                this::mayUseRangedWeapons,
                this::putRangedAway
            )
        );

        // No goal flags, like the other weapon goals.
        goalSelector.addGoal(
            2,
            new com.predator.common.gameplay.entity.living.yautja.goal.YautjaGatedGoal(
                new YautjaBowGoal(this),
                this::mayUseRangedWeapons,
                this::putRangedAway
            )
        );

        // No goal flags; the slam is a situational crowd answer on its own cooldown.
        goalSelector.addGoal(
            2,
            new com.predator.common.gameplay.entity.living.yautja.goal.YautjaGatedGoal(
                new YautjaBattleaxeSlamGoal(this),
                this::mayUseWeapons,
                this::putWeaponsAway
            )
        );

        // No flags, always running: healing never blocks moving or fighting. See YautjaHealing.
        goalSelector.addGoal(2, new com.predator.common.gameplay.entity.living.yautja.goal.YautjaHealGoal(this));

        // The chain whip, and the mine-and-whip combo. No flags, like every gauntlet goal. See YautjaWhipGoal.
        goalSelector.addGoal(
            2,
            new com.predator.common.gameplay.entity.living.yautja.goal.YautjaGatedGoal(
                new com.predator.common.gameplay.entity.living.yautja.goal.YautjaWhipGoal(this),
                this::mayUseWhip,
                this::putWeaponsAway
            )
        );

        // The plasma shuriken, fired from the gauntlet. See YautjaPlasmaShurikenGoal.
        goalSelector.addGoal(
            2,
            new com.predator.common.gameplay.entity.living.yautja.goal.YautjaGatedGoal(
                new com.predator.common.gameplay.entity.living.yautja.goal.YautjaPlasmaShurikenGoal(this),
                this::mayUseRangedWeapons,
                this::putRangedAway
            )
        );

        // The ambush at a hidden target's way out, occasional trail traps, and fire pellets at flammable cover. No
        // flags; the
        // trap goal stands down during an ambush.
        var ambush = new com.predator.common.gameplay.entity.living.yautja.goal.YautjaAmbushGoal(this);

        // Gated like the trap goal: the ambush plants a mine, and a bare-handed fight uses no weapons. The trap goal
        // keeps the inner goal, which the gate still ticks, for its isActive() check.
        goalSelector.addGoal(
            2,
            new com.predator.common.gameplay.entity.living.yautja.goal.YautjaGatedGoal(ambush, this::mayUseWeapons)
        );
        goalSelector.addGoal(
            2,
            new com.predator.common.gameplay.entity.living.yautja.goal.YautjaGatedGoal(
                new com.predator.common.gameplay.entity.living.yautja.goal.YautjaTrapGoal(this, ambush),
                this::mayUseWeapons,
                this::putWeaponsAway
            )
        );
        goalSelector.addGoal(
            2,
            new com.predator.common.gameplay.entity.living.yautja.goal.YautjaGatedGoal(
                new com.predator.common.gameplay.entity.living.yautja.goal.YautjaFirePelletGoal(this),
                this::mayUseWeapons,
                this::putWeaponsAway
            )
        );

        // Flagless: throwing at prey it cannot walk to must not interrupt GOAP.
        goalSelector.addGoal(
            2,
            new com.predator.common.gameplay.entity.living.yautja.goal.YautjaGatedGoal(
                new YautjaThrowGoal(this),
                this::mayUseWeapons,
                this::putWeaponsAway
            )
        );

        // Grenades from its loadout, at groups and at prey out of reach. Gated like every weapon: none in a bare-handed
        // fight. See YautjaGrenadeGoal.
        goalSelector.addGoal(
            2,
            new com.predator.common.gameplay.entity.living.yautja.goal.YautjaGatedGoal(
                new com.predator.common.gameplay.entity.living.yautja.goal.YautjaGrenadeGoal(this),
                this::mayUseWeapons,
                this::putWeaponsAway
            )
        );

        // Flagless. A net is a capture tool, fired at prey that is getting away (see YautjaNetGoal).
        goalSelector.addGoal(
            2,
            new com.predator.common.gameplay.entity.living.yautja.goal.YautjaGatedGoal(
                new YautjaNetGoal(this),
                this::mayUseWeapons,
                this::putWeaponsAway
            )
        );

        // Flagless. The thrown spear is a fresh stack, so the yautja stays armed.
        goalSelector.addGoal(
            2,
            new com.predator.common.gameplay.entity.living.yautja.goal.YautjaGatedGoal(
                new YautjaSpearThrowGoal(this),
                this::mayUseRangedWeapons,
                this::putRangedAway
            )
        );

        goalSelector.addGoal(6, new YautjaCloakGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers(Yautja.class));

        // Kept: the target selector only decides getTarget(), which the caster, cloak goal and pursuit-navigator switch
        // read. GOAP senses targets through the same YautjaPredicates gate.
        targetSelector.addGoal(
            2,
            new NearestAttackableTargetGoal<>(
                this,
                LivingEntity.class,
                // mustSee = true: otherwise it locks onto things behind walls, underground or overhead.
                true,
                target -> YautjaPredicates.isThreateningTarget(this, target)
            ).setUnseenMemoryTicks(DOOR_PERSISTENCE_TICKS)
        );
    }

    /**
     * Never a worshipper: they serve the yautja. Covers the targets the predicate gate does not see, such as revenge
     * after a stray worshipper spear (HurtByTargetGoal) and the alert passed to nearby yautja.
     */
    @Override
    public boolean canAttack(@NotNull LivingEntity target) {
        return !YautjaPredicates.isWorshipper(target) && super.canAttack(target);
    }

    /**
     * Ticks a yautja must sit still with leaves round its body before it lets go. It can walk into the side of a canopy
     * and end up inside it, where the pathfinder (which counts leaves as solid) finds no route. Stuck that long, leaves
     * stop holding it for {@link #LEAF_DROP_TICKS} and it drops, unhurt, to the first non-leaf below; if it lands still
     * buried, the next time it is set on clear ground under the tree ({@link #findGroundUnderTree}).
     */
    private static final int LEAF_STUCK_TICKS = 60;

    private static final int LEAF_DROP_TICKS = 40;

    private int leafStuckTicks;

    private int leafDropTicks;

    /** Drops that have not freed it since it was last clear of leaves. */
    private int leafDropAttempts;

    private double leafStuckX;

    private double leafStuckY;

    private double leafStuckZ;

    /**
     * {@return whether leaves have stopped holding this yautja up, because it is dropping out of a tree it was stuck
     * in}
     */
    public boolean isDroppingThroughLeaves() {
        return leafDropTicks > 0;
    }

    private void tickLeafEscape() {
        if (leafDropTicks > 0) {
            leafDropTicks--;
            // It let go on purpose: the drop does not hurt it.
            fallDistance = 0.0F;
            return;
        }

        if (isClimbing() || isPassenger() || isNoAi() || isDeadOrDying()) {
            leafStuckTicks = 0;
            return;
        }

        var feet = blockPosition();
        var inLeaves = false;

        for (var up = 0; up < 3 && !inLeaves; up++) {
            inLeaves = level().getBlockState(feet.above(up)).is(net.minecraft.tags.BlockTags.LEAVES);
        }

        var moved = distanceToSqr(leafStuckX, leafStuckY, leafStuckZ) > 0.25;

        if (!inLeaves) {
            leafDropAttempts = 0;
        }

        if (!inLeaves || moved) {
            leafStuckTicks = 0;
            leafStuckX = getX();
            leafStuckY = getY();
            leafStuckZ = getZ();
            return;
        }

        if (++leafStuckTicks >= LEAF_STUCK_TICKS) {
            leafStuckTicks = 0;
            getNavigation().stop();

            if (leafDropAttempts++ == 0) {
                leafDropTicks = LEAF_DROP_TICKS;
                return;
            }

            // The drop left it on a branch: down to the ground under the tree.
            var ground = findGroundUnderTree(feet);

            if (ground != null) {
                fallDistance = 0.0F;
                teleportTo(ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5);
                leafDropAttempts = 0;
            }
        }
    }

    /** {@return the nearest clear standing place on the ground under a tree, within 3 blocks to the side, or null} */
    private @Nullable net.minecraft.core.BlockPos findGroundUnderTree(net.minecraft.core.BlockPos from) {
        net.minecraft.core.BlockPos best = null;
        var bestDistance = Double.MAX_VALUE;
        var cursor = new net.minecraft.core.BlockPos.MutableBlockPos();

        for (var dx = -3; dx <= 3; dx++) {
            for (var dz = -3; dz <= 3; dz++) {
                for (var y = from.getY(); y > Math.max(level().getMinBuildHeight(), from.getY() - 40); y--) {
                    cursor.set(from.getX() + dx, y - 1, from.getZ() + dz);

                    var below = level().getBlockState(cursor);

                    // Down through the tree and the air under it to the first real floor.
                    if (
                        below.is(net.minecraft.tags.BlockTags.LEAVES)
                            || below.is(net.minecraft.tags.BlockTags.LOGS)
                            || below.getCollisionShape(level(), cursor).isEmpty()
                    ) {
                        continue;
                    }

                    var feet = new net.minecraft.core.BlockPos(from.getX() + dx, y, from.getZ() + dz);

                    if (
                        below.isFaceSturdy(level(), cursor, net.minecraft.core.Direction.UP)
                            && level().getFluidState(feet).isEmpty()
                            && !com.predator.common.gameplay.entity.living.yautja.YautjaSpawning.isInTree(level(), feet)
                            && level().getBlockState(feet).getCollisionShape(level(), feet).isEmpty()
                            && level().getBlockState(feet.above()).getCollisionShape(level(), feet.above()).isEmpty()
                            && level().getBlockState(feet.above(2)).getCollisionShape(level(), feet.above(2)).isEmpty()
                    ) {
                        var distance = feet.distSqr(from);

                        if (distance < bestDistance) {
                            bestDistance = distance;
                            best = feet;
                        }
                    }

                    break;
                }
            }
        }

        return best;
    }

    @Override
    public void tick() {
        super.tick();

        if (!level().isClientSide) {
            tickLeafEscape();
        }

        // A Youngblood Challenge yautja whose challenge is over (or was lost while unloaded) leaves.
        if (
            tickCount % 100 == 0
                && level() instanceof net.minecraft.server.level.ServerLevel serverLevel
                && getTags().contains(com.predator.common.gameplay.challenge.YoungbloodChallenge.MEMBER_TAG)
                && !com.predator.common.gameplay.challenge.YoungbloodChallenge.isMember(serverLevel, getUUID())
        ) {
            serverLevel.sendParticles(
                net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE,
                getX(),
                getY() + 1.0,
                getZ(),
                30,
                0.6,
                0.8,
                0.6,
                0.02
            );
            discard();
            return;
        }

        // Profiler laps (/blib perf); free while no session runs.
        var perfLap = com.blib.api.common.perf.v1.BLibPerf.start();
        checkMask();
        checkThaw();
        perfLap = com.blib.api.common.perf.v1.BLibPerf.lap(this, "yautja.mask+armour", perfLap);

        // Wounded to the threshold in phase 2: it flees (once). If it may not flee now, the hold is released so the
        // fight can end normally.
        if (
            huntedPlayer != null && !huntEscaped && !level().isClientSide && level() instanceof ServerLevel huntLevel
                && getHealth() <= getMaxHealth() * ESCAPE_HEALTH_FRACTION + 0.01F
        ) {
            if (com.predator.common.gameplay.hunt.HuntDirector.mayEscape(huntLevel, this)) {
                com.predator.common.gameplay.hunt.HuntDirector.escape(huntLevel, this);
            } else {
                huntEscaped = true;
            }
        }

        // A Hunter the hunt no longer recognises (the night ended, the hunt was stopped, or a stale copy came back
        // with a reloaded chunk after a fresh one was sent) leaves rather than wandering the world.
        if (
            huntedPlayer != null && tickCount % 100 == 0 && level() instanceof ServerLevel serverLevel
                && !com.predator.common.gameplay.hunt.HuntDirector.isCurrentHunter(serverLevel, this)
        ) {
            discard();
            return;
        }

        perfLap = com.blib.api.common.perf.v1.BLibPerf.lap(this, "yautja.hunt", perfLap);
        updateAirborneTicks();

        // A player running from this yautja loses clan reputation. Once a second.
        if (!level().isClientSide && tickCount % 20 == 0) {
            com.predator.common.gameplay.clan.ClanRepFlee.tick(this);
        }

        // A netted yautja is held as well: no dodge, climb, leap or queued strike (the net only stops its planner and
        // walking, and these move it directly). A strike queued before the net hit is dropped.
        var netted = !level().isClientSide && com.predator.common.gameplay.net.PredatorNet.isNetted(this);
        if (netted) {
            clearPendingStrike();
        }

        // A shackled yautja does none of its own reactions; it only heals with its own items. See Shackles.yautjaActs.
        if (!level().isClientSide && com.predator.common.gameplay.shackle.Shackles.yautjaActs(this) && !netted) {
            // The rush is granted here so it fires whether or not the fall-back leap does. Also decays the burst-damage
            // window.
            YautjaThreatAssessment.tickRush(this);

            if (tickCount - recentDamageTick > YautjaThreatAssessment.BURST_WINDOW_TICKS) {
                recentDamage = 0.0F;
            }

            // Wall grab before leap, so it never leaps off a wall it just grabbed. Weapons are matched only on a change
            // of
            // target; every tick would cancel swings mid-animation.
            var target = getTarget();

            if (weaponRepickQueued || target != lastMatchedTarget) {
                weaponRepickQueued = false;
                lastMatchedTarget = target;
                matchWeaponTo(target);
            } else if (target != null && tickCount % WEAPON_RANGE_CHECK_TICKS == 0) {
                // The range half of the choice is re-checked on a timer, since distance changes mid-fight.
                matchWeaponTo(target);
            }

            // Crawl when the navigator says the path needs it, or whenever the head is actually obstructed - a yautja
            // under a
            // low overhang with no path would otherwise stand with its head in a block and suffocate.
            perfLap = com.blib.api.common.perf.v1.BLibPerf.lap(this, "yautja.rush+weaponMatch", perfLap);
            setCrawling(getPathNavigator().getPostureView().shouldCrawl() || isHeadObstructed());
            perfLap = com.blib.api.common.perf.v1.BLibPerf.lap(this, "yautja.posture", perfLap);

            // Spot a rocket in flight and roll before it lands. Gated on the dodge cooldown rather than isDodging(),
            // since the weave's hops also hold the body as a dodge. The box query runs every tick only in a fight (a
            // target, or hurt in the last 5 seconds); a calm yautja looks every 4th tick, staggered by id, which still
            // catches a rocket fired at it from 8 blocks out.
            if (
                tickCount >= nextDodgeTick
                    && (getTarget() != null || getLastHurtByMob() != null || (tickCount + getId()) % 4 == 0)
            ) {
                var threat = YautjaDodge.incomingThreat(this, THREAT_WATCH_RADIUS);

                if (threat != null) {
                    tryDodge(threat);
                }
            }

            perfLap = com.blib.api.common.perf.v1.BLibPerf.lap(this, "yautja.dodgeWatch", perfLap);
            YautjaWaterExit.tick(this);
            perfLap = com.blib.api.common.perf.v1.BLibPerf.lap(this, "yautja.waterExit", perfLap);
            YautjaClimb.tick(this);
            perfLap = com.blib.api.common.perf.v1.BLibPerf.lap(this, "yautja.climb", perfLap);
            YautjaJump.tick(this);
            perfLap = com.blib.api.common.perf.v1.BLibPerf.lap(this, "yautja.jump", perfLap);

            // A blow waiting for its clip's impact frame lands here (YautjaCombat.tickPendingStrike).
            YautjaCombat.tickPendingStrike(this);

            perfLap = com.blib.api.common.perf.v1.BLibPerf.lap(this, "yautja.pendingStrike", perfLap);

            // A mob's held item is never ticked by vanilla, so the combi stick's extend/retract is driven here.
            if (getMainHandItem().getItem() instanceof CombiStickItem) {
                CombiStickItem.tickState(getMainHandItem(), level(), this, true);
            }

            // Draws this mob's BLib path as particles for players with /avp_predator debug path on. Costs one empty-set
            // test per
            // tick when nobody is watching.
            perfLap = com.blib.api.common.perf.v1.BLibPerf.lap(this, "yautja.combistick", perfLap);
            PredatorPathDebug.draw(this, getPathNavigator());
            PredatorPathDiagnostics.tick(this);
            PredatorCasterTestMode.tick(this);
            com.blib.api.common.perf.v1.BLibPerf.lap(this, "yautja.debugTools", perfLap);
        }

        if (level().isClientSide) {
            updateSwimPitch();
            dispatchBodyAnimations();
            dispatchCasterAnimations();
            dispatchAttackAnimations();
            dispatchRoarAnimation();
            dispatchBowAnimations();
            actionSequencesSeen = true;
            dispatchDodgeAnimation();
            dispatchSpearAnimations();
        }

        if (!level().isClientSide && (getVehicle() instanceof Boat || getVehicle() instanceof Minecart)) {
            stopRiding();
        }
    }

    /**
     * Airtime that counts as a real jump or fall when it ends; shorter airtime (a step-up, a briefly lost onGround) is
     * not a landing. Matches the jump clip's YautjaBodyState.AIRBORNE_TICKS_FOR_JUMP. Counted on both sides, unsynced:
     * the client sees onGround itself.
     */
    private static final int MIN_AIRBORNE_TICKS_FOR_LANDING = 4;

    private void updateAirborneTicks() {
        if (onGround() || isClimbing() || isInWater()) {
            if (airborneTicks >= MIN_AIRBORNE_TICKS_FOR_LANDING) {
                ticksSinceLanding = 0;
            } else if (ticksSinceLanding < Integer.MAX_VALUE) {
                ticksSinceLanding++;
            }

            airborneTicks = 0;
            return;
        }

        airborneTicks++;
    }

    /** {@return the smoothed swim pitch in degrees, positive nose-down; zero on land} */
    public float getClientSwimPitch() {
        return clientSwimPitch;
    }

    /**
     * Eases the body pitch toward the direction of travel while swimming, and back to level otherwise. Uses the
     * movement vector, not the look direction; below the movement floor the last angle is held so treading water does
     * not snap it flat.
     */
    private void updateSwimPitch() {
        var target = 0.0F;

        if (isSwimming()) {
            var dx = getX() - xo;
            var dy = getY() - yo;
            var dz = getZ() - zo;
            var horizontal = Math.sqrt(dx * dx + dz * dz);

            if (horizontal + Math.abs(dy) > SWIM_PITCH_MOVEMENT_FLOOR) {
                // Positive when descending, matching vanilla's xRot convention.
                target = (float) (-Mth.atan2(dy, horizontal) * Mth.RAD_TO_DEG);
            } else {
                target = clientSwimPitch;
            }

            target = Mth.clamp(target, -SWIM_PITCH_LIMIT, SWIM_PITCH_LIMIT);
        }

        clientSwimPitch += (target - clientSwimPitch) * SWIM_PITCH_SMOOTHING;
    }

    /** The player tick a morph copy last advanced on; see {@link #tickAsMorph}. */
    private int lastMorphTick = Integer.MIN_VALUE;

    /**
     * ReMorphed / Walkers: drives a morph copy of this yautja from the player wearing it. Walkers never ticks its copy,
     * and the yautja picks its locomotion clips in its own client tick, so without this the copy never animates. Called
     * every frame Walkers draws the copy; only the first frame of each player tick moves it to the player, updates the
     * airborne counters and runs the clip choice. A real yautja never reaches this.
     */
    public void tickAsMorph(net.minecraft.world.entity.player.Player player) {
        if (player.tickCount == lastMorphTick) {
            return;
        }

        lastMorphTick = player.tickCount;

        xo = player.xo;
        yo = player.yo;
        zo = player.zo;
        setPosRaw(player.getX(), player.getY(), player.getZ());
        setOnGround(player.onGround());

        updateAirborneTicks();
        dispatchBodyAnimations();
    }

    /**
     * Plays the locomotion clip matching how the yautja is actually moving, once per change. Client-side, where Az
     * commands dispatch and every input is already known (see {@link YautjaBodyState}).
     */
    private void dispatchBodyAnimations() {
        var state = YautjaBodyState.select(this);

        if (state == lastDispatchedBodyState) {
            return;
        }

        lastDispatchedBodyState = state;

        switch (state) {
            case IDLE -> animationDispatcher.idle();
            case WALK -> animationDispatcher.walk();
            case RUN -> animationDispatcher.run();
            case SWIM -> animationDispatcher.swim();
            case DODGE -> { /* dispatched as an event, like the roar */ }
            case ROAR -> { /* the roar is dispatched as an event, not by locomotion state */ }
            case CRAWL -> animationDispatcher.crawl();
            case CLIMB_SLOW -> animationDispatcher.climbSlow();
            case CLIMB_FAST -> animationDispatcher.climbFast();
            // Two idle clips; each yautja keeps to one, chosen from its id.
            case CLIMB_IDLE -> {
                if ((getId() & 1) == 0) {
                    animationDispatcher.climbIdleLeft();
                } else {
                    animationDispatcher.climbIdleRight();
                }
            }
            case JUMP -> animationDispatcher.jump();
            case LAND -> animationDispatcher.land();
        }
    }

    /**
     * Plays the caster clip that matches the synced state, once per change. The caster clips touch only
     * {@code gCasterMount}, {@code gCasterArm} and {@code gCaster}, so their own track cannot fight the body clips.
     */
    private void dispatchCasterAnimations() {
        var state = getCasterState();

        if (state == lastDispatchedCasterState) {
            return;
        }

        lastDispatchedCasterState = state;

        switch (state) {
            case STOWED -> animationDispatcher.casterIdle();
            case DEPLOYING -> animationDispatcher.casterAim();
            case READY -> animationDispatcher.casterReady();
            case FIRING -> animationDispatcher.casterShoot();
            case DISARMING -> animationDispatcher.casterDisarm();
        }
    }

    public void checkMask() {
        if (level().isClientSide || !hasMask()) {
            return;
        }

        var overHalfHealth = getHealth() > getMaxHealth() / 2;

        if (!overHalfHealth) {
            setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);

            // Hung off the mask break itself, so the roar and the mask always agree; YautjaAnimator already hides
            // gArmorMask once
            // hasMask() is false.
            if (tickCount >= nextRoarTick && level() instanceof ServerLevel serverLevel) {
                roarUntilTick = tickCount + YautjaRoar.ROAR_TICKS;
                nextRoarTick = tickCount + YautjaRoar.COOLDOWN_TICKS;

                entityData.set(DATA_ROAR_SEQUENCE, (byte) (entityData.get(DATA_ROAR_SEQUENCE) + 1));
                YautjaRoar.roar(serverLevel, this);
            }
        }
    }

    // ---------------------------------------------------------------- Hunter armour stages

    /** A Hunter's defence lost per missing armour piece. */
    private static final double DEFENCE_LOST_PER_PIECE = 0.15;

    // Only the mask comes off now (at half health, checkMask); legs and chest stay on. A Hunter still loses 15% defence
    // with it (huntDefenceScale).

    // ---------------------------------------------------------------- Capture and freezing

    /**
     * A yautja can only be caught at or under this share of health, and only with the shackles (PredatorCaptureRules).
     */
    public static final float CAPTURE_HEALTH = 0.15F;

    /**
     * {@return whether this yautja can never be caught or frozen solid} Hunters and champions: they take cold damage
     * but never fully freeze.
     */
    public boolean isUncatchable() {
        return isHunter() || getYautjaClass().isChampion();
    }

    /** {@return whether this yautja is weakened enough to be caught} At or under {@link #CAPTURE_HEALTH}. */
    public boolean isWeakenedForCapture() {
        return getHealth() <= getMaxHealth() * CAPTURE_HEALTH;
    }

    /** Whether it was frozen solid last tick, to catch the moment it thaws. Not saved: see {@link #checkThaw}. */
    private boolean wasFrozenSolid;

    /**
     * On the tick a frozen yautja thaws: unshackled, it breaks free of any lead, cord or chain (only shackles can hold
     * a thawed yautja); shackled and over 15% health, it breaks free of everything unless it was shackled before it
     * froze. At 15% or under it stays shackled. The last-tick flag is not saved; after a reload the thaw is still
     * caught.
     */
    private void checkThaw() {
        if (level().isClientSide) {
            return;
        }

        var frozen = com.blib.api.common.capture.v1.FreezeRules.isFrozen(this);

        if (wasFrozenSolid && !frozen && isAlive()) {
            if (com.predator.common.gameplay.shackle.Shackles.isShackled(this)) {
                com.blib.api.common.capture.v1.CaptureRules.onThawed(this, !isWeakenedForCapture());
            } else {
                removeTag(com.blib.api.common.capture.v1.CaptureRules.HELD_WHEN_FROZEN_TAG);
                com.blib.api.common.capture.v1.CaptureRules.breakOut(this);
            }
        }

        wasFrozenSolid = frozen;
    }

    public boolean hasChestPiece() {
        return !getItemBySlot(EquipmentSlot.CHEST).isEmpty();
    }

    /**
     * {@return the share of its defence a Hunter keeps} 15% gone per missing piece (legs, mask, chest); 1 for others.
     */
    private double huntDefenceScale() {
        if (!isHunter()) {
            return 1.0;
        }

        var lost = 0;

        if (getItemBySlot(EquipmentSlot.LEGS).isEmpty()) {
            lost++;
        }

        if (!hasMask()) {
            lost++;
        }

        if (!hasChestPiece()) {
            lost++;
        }

        return 1.0 - DEFENCE_LOST_PER_PIECE * lost;
    }

    public boolean hasMask() {
        return getItemBySlot(EquipmentSlot.HEAD).getItem() == PredatorArmorItems.JUNGLE_PREDATOR_HELMET.get();
    }

    @Override
    public boolean startRiding(@NotNull Entity entity, boolean force) {
        if (entity instanceof Boat || entity instanceof Minecart) {
            return false;
        }

        return super.startRiding(entity, force);
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(
        @NotNull ServerLevelAccessor serverLevelAccessor,
        @NotNull DifficultyInstance difficultyInstance,
        @NotNull MobSpawnType mobSpawnType,
        @Nullable SpawnGroupData spawnGroupData
    ) {
        // Seen by the spacing check for the rest of this tick (YautjaSpawning caches positions per tick).
        YautjaSpawning.noteSpawning(serverLevelAccessor.getLevel(), getX(), getY(), getZ());
        // The look is rolled from the class. A /summon's NBT and a spawn egg's SpawnClass load after finalizeSpawn, so
        // they
        // override this roll.
        if (!lookFromSave) {
            // Natural spawns are 75% Youngblood, 25% Blooded. The classic egg, /summon and the hunt give what they
            // asked for.
            var naturalSpawn = mobSpawnType == MobSpawnType.NATURAL || mobSpawnType == MobSpawnType.CHUNK_GENERATION;

            if (naturalSpawn && getYautjaClass() == YautjaClass.BLOODED && random.nextFloat() < NATURAL_YOUNGBLOOD_CHANCE) {
                entityData.set(DATA_CLASS, YautjaClass.YOUNGBLOOD.serializedName());
            }

            setClassAndRollLook(getYautjaClass());
        }

        // Apply the class's tier attributes and start at full health.
        applyTierAttributes();
        setHealth(getMaxHealth());

        equipArmour();
        rollLoadout();

        return super.finalizeSpawn(serverLevelAccessor, difficultyInstance, mobSpawnType, spawnGroupData);
    }

    /**
     * The worn set every yautja spawns in. Separate because a monster spawner with a class egg skips finalizeSpawn, so
     * the SpawnClass path in readAdditionalSaveData dresses the yautja itself.
     */
    private void equipArmour() {
        setItemSlot(EquipmentSlot.HEAD, new ItemStack(PredatorArmorItems.JUNGLE_PREDATOR_HELMET.get()));
        setItemSlot(EquipmentSlot.CHEST, new ItemStack(PredatorArmorItems.JUNGLE_PREDATOR_CHESTPLATE.get()));
        setItemSlot(EquipmentSlot.LEGS, new ItemStack(PredatorArmorItems.JUNGLE_PREDATOR_LEGGINGS.get()));
        setItemSlot(EquipmentSlot.FEET, new ItemStack(PredatorArmorItems.JUNGLE_PREDATOR_BOOTS.get()));
    }

    /** Natural spawns: 75% Youngblood, 25% Blooded. */
    public static final float NATURAL_YOUNGBLOOD_CHANCE = 0.75F;

    /**
     * The weapons and kit it carries, for its tier. Called at spawn and again when its class changes. Unblooded and
     * Youngblood carry a limited kit (one melee weapon - sword, axe or combi stick - plus shuriken, net and the like,
     * and grenades only for blasting); Blooded and up get the full loadout. A Youngblood has no darts, so nothing to
     * fight with while swimming.
     */
    public void rollLoadout() {
        // A shackled yautja stays disarmed: nothing hands its weapons back.
        if (isDisarmed()) {
            return;
        }

        inventory.clear();
        setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);

        if (closesIn()) {
            rollCloseInLoadout();
            return;
        }

        if (getTier().ordinal() <= YautjaTier.YOUNGBLOOD.ordinal()) {
            var melee = YOUNGBLOOD_MELEE_LOADOUT.get(random.nextInt(YOUNGBLOOD_MELEE_LOADOUT.size())).get();

            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(melee));
            inventory.addItemStack(new ItemStack(PredatorItems.SHURIKEN.get(), 4));

            for (var healing : healingLoadout()) {
                inventory.addItemStack(healing);
            }

            inventory.addItemStack(new ItemStack(PredatorItems.NET.get()));
            inventory.addItemStack(new ItemStack(PredatorItems.FIRE_PELLET.get(), 8));

            // Grenades only for blasting a way through (a siege) - YautjaGrenadeGoal never throws one in a fight
            // for a Youngblood.
            stockGrenades();

            return;
        }

        // Full loadout: one melee weapon in hand, one ranged in the rack (the bow brings arrows), two healing items,
        // darts,
        // nets, fire pellets, trip mines and the chain whip. Ammunition is never spent (hasAmmo); healing items are.
        var melee = MELEE_LOADOUT.get(random.nextInt(MELEE_LOADOUT.size())).get();
        var ranged = RANGED_LOADOUT.get(random.nextInt(RANGED_LOADOUT.size())).get();

        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(melee));
        inventory.addItemStack(
            ranged == PredatorItems.SHURIKEN.get() || ranged == PredatorItems.PLASMA_SHURIKEN.get()
                ? new ItemStack(ranged, 4)
                : new ItemStack(ranged)
        );

        // A 50/50 chance of these instead of normal arrows with the veritanium bow.
        if (ranged == PredatorItems.VERITANIUM_BOW.get()) {
            var arrows = random.nextBoolean() ? PredatorItems.VERITANIUM_ARROW.get() : net.minecraft.world.item.Items.ARROW;

            inventory.addItemStack(new ItemStack(arrows, 16));
        }

        for (var healing : healingLoadout()) {
            inventory.addItemStack(healing);
        }

        inventory.addItemStack(new ItemStack(PredatorItems.VERITANIUM_DART.get(), 16));
        inventory.addItemStack(new ItemStack(PredatorItems.NET.get()));
        inventory.addItemStack(new ItemStack(PredatorItems.FIRE_PELLET.get(), 8));
        inventory.addItemStack(new ItemStack(com.predator.common.registry.init.PredatorBlocks.TRIP_MINE_BLOCK.get().asItem(), 2));
        inventory.addItemStack(new ItemStack(PredatorItems.CHAIN_WHIP.get()));

        stockGrenades();
    }

    /**
     * The Midnight Clan's kit: one of battleaxe, axe or sword in hand (Youngblood and Unblooded keep to sword or axe),
     * the smart disc from Blooded up, the net, healing, fire pellets, trip mines from Blooded up, and grenades for
     * blasting. No bow, darts, shuriken, combistick or whip.
     */
    private void rollCloseInLoadout() {
        var young = getTier().ordinal() <= YautjaTier.YOUNGBLOOD.ordinal();
        var choices = young ? CLOSE_IN_YOUNGBLOOD_MELEE_LOADOUT : CLOSE_IN_MELEE_LOADOUT;

        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(choices.get(random.nextInt(choices.size())).get()));

        if (!young) {
            inventory.addItemStack(new ItemStack(PredatorItems.SMART_DISC.get()));
        }

        for (var healing : healingLoadout()) {
            inventory.addItemStack(healing);
        }

        inventory.addItemStack(new ItemStack(PredatorItems.NET.get()));
        inventory.addItemStack(new ItemStack(PredatorItems.FIRE_PELLET.get(), 8));

        if (!young) {
            inventory.addItemStack(new ItemStack(com.predator.common.registry.init.PredatorBlocks.TRIP_MINE_BLOCK.get().asItem(), 2));
        }

        stockGrenades();
    }

    /** The Midnight Clan's blades. */
    private static final java.util.List<java.util.function.Supplier<net.minecraft.world.item.Item>> CLOSE_IN_MELEE_LOADOUT = java.util.List
        .of(
            PredatorItems.VERITANIUM_SWORD::get,
            PredatorItems.VERITANIUM_AXE::get,
            PredatorItems.BATTLEAXE::get
        );

    /** A Midnight Youngblood or Unblooded: the sword or the axe. */
    private static final java.util.List<java.util.function.Supplier<net.minecraft.world.item.Item>> CLOSE_IN_YOUNGBLOOD_MELEE_LOADOUT =
        java.util.List.of(
            PredatorItems.VERITANIUM_SWORD::get,
            PredatorItems.VERITANIUM_AXE::get
        );

    /** A Youngblood's one melee weapon. */
    private static final java.util.List<java.util.function.Supplier<net.minecraft.world.item.Item>> YOUNGBLOOD_MELEE_LOADOUT =
        java.util.List.of(
            PredatorItems.VERITANIUM_SWORD::get,
            PredatorItems.VERITANIUM_AXE::get,
            PredatorItems.COMBI_STICK::get
        );

    /** The melee choices. Suppliers, so nothing touches the item registry before it exists. */
    private static final java.util.List<java.util.function.Supplier<net.minecraft.world.item.Item>> MELEE_LOADOUT = java.util.List.of(
        PredatorItems.VERITANIUM_SWORD::get,
        PredatorItems.VERITANIUM_AXE::get,
        PredatorItems.BATTLEAXE::get,
        PredatorItems.COMBI_STICK::get,
        PredatorItems.PLASMA_SWORD::get
    );

    /** The ranged choices; the veritanium bow brings arrows with it. */
    private static final java.util.List<java.util.function.Supplier<net.minecraft.world.item.Item>> RANGED_LOADOUT = java.util.List.of(
        PredatorItems.VERITANIUM_BOW::get,
        PredatorItems.PLASMA_BOW::get,
        PredatorItems.SHURIKEN::get,
        PredatorItems.SMART_DISC::get,
        // The plasma shuriken counts as ranged: carried in the rack and fired from the wrist
        // (YautjaPlasmaShurikenGoal).
        PredatorItems.PLASMA_SHURIKEN::get
    );

    // ---------------------------------------------------------------- grenades

    /** An ordinary yautja carries grenades half the time. */
    public static float GRENADE_CHANCE = 0.5F;

    /** Explosives every Hunter carries for breaching walls. */
    public static int HUNTER_BREACH_GRENADES = 2;

    /** Sticky grenades every yautja carries regardless of the random roll. */
    public static final int ALWAYS_STICKY_GRENADES = 2;

    /**
     * Gives it its grenades, replacing any it had; called at spawn and again by the hunt once a Hunter's tier is set.
     * Ordinary yautja: half the time, 2-3 of one random kind. Hunters: always {@link #HUNTER_BREACH_GRENADES}
     * explosives for walls plus 2-3 of one kind. Irradiated is half as likely and only for Elders and Clan Leaders.
     */
    public void stockGrenades() {
        // Slot by slot, so every grenade stack goes whatever its size.
        for (var slot = 0; slot < inventory.getSize(); slot++) {
            if (inventory.getItemStack(slot).getItem() instanceof com.predator.common.gameplay.item.grenade.YautjaGrenadeItem) {
                inventory.setItemStack(slot, ItemStack.EMPTY);
            }
        }

        // Two sticky grenades on every yautja, before the random roll, so it always has the siege option (YautjaSiege).
        inventory.addItemStack(
            new ItemStack(
                com.predator.common.gameplay.item.grenade.YautjaGrenadeItem
                    .forKind(com.predator.common.gameplay.item.grenade.GrenadeKind.STICKY),
                ALWAYS_STICKY_GRENADES
            )
        );

        if (isHunter()) {
            inventory.addItemStack(new ItemStack(PredatorItems.PRED_GRENADE_EXPLOSIVE.get(), HUNTER_BREACH_GRENADES));
        } else if (random.nextFloat() >= GRENADE_CHANCE) {
            return;
        }

        var kind = randomGrenadeKind();
        inventory.addItemStack(
            new ItemStack(com.predator.common.gameplay.item.grenade.YautjaGrenadeItem.forKind(kind), 2 + random.nextInt(2))
        );
    }

    private com.predator.common.gameplay.item.grenade.GrenadeKind randomGrenadeKind() {
        var irradiatedAllowed = getTier().ordinal() >= YautjaTier.ELDER.ordinal();
        // Weights: explosive, fire, sticky, freeze 2 each; irradiated 1 (and only for the top two tiers).
        var total = 8 + (irradiatedAllowed ? 1 : 0);
        var roll = random.nextInt(total);

        if (roll < 2) {
            return com.predator.common.gameplay.item.grenade.GrenadeKind.EXPLOSIVE;
        }

        if (roll < 4) {
            return com.predator.common.gameplay.item.grenade.GrenadeKind.FIRE;
        }

        if (roll < 6) {
            return com.predator.common.gameplay.item.grenade.GrenadeKind.STICKY;
        }

        if (roll < 8) {
            return com.predator.common.gameplay.item.grenade.GrenadeKind.FREEZE;
        }

        return com.predator.common.gameplay.item.grenade.GrenadeKind.IRRADIATED;
    }

    /** Half the time, one or two of a grenade it was still carrying, on top of the loot table. */
    private void dropCarriedGrenade() {
        if (random.nextBoolean()) {
            return;
        }

        for (var kind : com.predator.common.gameplay.item.grenade.GrenadeKind.values()) {
            var item = com.predator.common.gameplay.item.grenade.YautjaGrenadeItem.forKind(kind);

            if (inventory.hasItem(item)) {
                spawnAtLocation(new ItemStack(item, inventory.hasItem(item, 2) && random.nextBoolean() ? 2 : 1));
                return;
            }
        }
    }

    /**
     * Two Healing II potions; potions do not stack, so they take two slots. Resolved here, never in a static field,
     * since vanilla's Potions registers itself on first touch.
     */
    private java.util.List<ItemStack> healingLoadout() {
        // No regeneration items: every yautja carries two Healing II potions.
        return java.util.List.of(
            potion(net.minecraft.world.item.alchemy.Potions.STRONG_HEALING),
            potion(net.minecraft.world.item.alchemy.Potions.STRONG_HEALING)
        );
    }

    private static ItemStack potion(net.minecraft.core.Holder<net.minecraft.world.item.alchemy.Potion> type) {
        return net.minecraft.world.item.alchemy.PotionContents.createItemStack(net.minecraft.world.item.Items.POTION, type);
    }

    public void setMoveControl(MoveControl moveControl) {
        this.moveControl = moveControl;
    }

    public void setNavigation(PathNavigation navigation) {
        this.navigation = navigation;
    }

    /**
     * BLib's pathfinder handles ground and water in one navigator and hands off to {@code WaterPathMovementController}
     * itself, so this only tells vanilla whether to treat the entity as swimming.
     */
    @Override
    public void updateSwimming() {
        if (!level().isClientSide) {
            setSwimming(isEffectiveAi() && isUnderWater());
        }
    }

    @Override
    public void travel(@NotNull Vec3 vec3) {
        // Climbing sets its own delta every tick in YautjaClimb; super would add gravity and stall the climb.
        if (isClimbing()) {
            move(MoverType.SELF, getDeltaMovement());
            return;
        }

        if (isControlledByLocalInstance() && isUnderWater()) {
            moveRelative(0.01F, vec3);
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.8));
        } else {
            super.travel(vec3);
        }
    }

    /**
     * Clicking while it stalks (cloaked, or with a target), softer idle sounds otherwise; each picks a random variant.
     */
    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return getTarget() != null || com.predator.common.gameplay.cloak.PredatorCloak.isCloaked(this)
            ? PredatorSoundEvents.YAUTJA_CLICK.get()
            : PredatorSoundEvents.YAUTJA_IDLE.get();
    }

    /**
     * Ordinary yautja have a death cry. A Hunter has none: its gauntlet's self-destruct laugh plays instead (see
     * {@link #die}); with the self-destruct rule off it falls back to the ordinary cry.
     */
    @Override
    protected @Nullable SoundEvent getDeathSound() {
        if (isHunter() && com.predator.common.registry.init.PredatorGameRules.isSelfDestructEnabled(level())) {
            return null;
        }

        return PredatorSoundEvents.YAUTJA_DEATH.get();
    }

    /** Taking damage: one of five pain sounds. */
    @Override
    protected @Nullable SoundEvent getHurtSound(net.minecraft.world.damagesource.@NotNull DamageSource damageSource) {
        return PredatorSoundEvents.YAUTJA_HURT.get();
    }

    /** A hunter is quiet: on average one sound every ~15 s, not vanilla's chatty 4 s. */
    @Override
    public int getAmbientSoundInterval() {
        return 300;
    }
}
