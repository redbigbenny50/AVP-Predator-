package com.predator.common.gameplay.clan;

import com.predator.common.gameplay.arena.ArenaFights;
import com.predator.common.gameplay.challenge.YoungbloodChallenge;
import com.predator.common.gameplay.entity.living.worshipper.WorshipperEntity;
import com.predator.common.gameplay.entity.living.yautja.Yautja;
import com.predator.common.gameplay.wright.skull.XenoSkullCaste;
import com.predator.common.gameplay.wright.skull.XenoSkullItem;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.StructureTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/**
 * Where clan reputation is earned and lost: worthy kills (xenos, or monsters with 40+ health) with every clan,
 * defending worshippers, trading and altar offerings with the Jungle clan, and witnessed kills of worshippers,
 * villagers or colonists as losses. Capturing a yautja costs rep with its clan. Hunts pay in HuntDirector and fleeing
 * in {@link ClanRepFlee}; arena mobs and Youngblood Challenge yautja earn nothing here.
 */
public final class ClanRepEvents {

    public static final int WORTHY_HEALTH = 40;

    public static final int WORTHY_DAILY = 30;

    public static final int DEFEND_EACH = 5;

    public static final int DEFEND_DAILY = 100;

    public static final int VILLAGER_LOSS = -25;

    public static final int WORSHIPPER_LOSS = -150;

    public static final int TRADE_EACH = 2;

    public static final int TRADE_DAILY = 60;

    public static final int TRADE_GENERAL_EACH = 2;

    public static final int TRADE_GENERAL_DAILY = 20;

    public static final int ALTAR_EACH = 15;

    public static final int ALTAR_DAILY = 4;

    public static final int CAPTURE_LOSS = -100;

    /** Hunter kills pay rep by tier: Youngblood, Blooded, Elite, Elder, Clan Leader. */
    public static final int[] HUNT_WON = { 150, 250, 400, 600, 800 };

    /** Losing a hunt costs the same as losing a tier challenge. */
    public static final int HUNT_LOST = -50;

    private static final TagKey<EntityType<?>> XENOMORPHS = TagKey.create(
        Registries.ENTITY_TYPE,
        ResourceLocation.fromNamespaceAndPath("avp_alien", "xenomorphs")
    );

    private static final ResourceLocation COLONIST = ResourceLocation.fromNamespaceAndPath("avp_human", "colonist");

    private static final double WITNESS_RANGE = 32.0;

    private ClanRepEvents() {}

    /** From the start of every death's drops (MixinLivingEntity_ClanRep). */
    public static void onDeath(ServerLevel level, LivingEntity victim, DamageSource source) {
        var killer = source.getEntity() instanceof ServerPlayer player
            ? player
            : victim.getKillCredit() instanceof ServerPlayer player ? player : null;

        if (
            killer == null || killer.isSpectator() || ArenaFights.isArenaMob(victim) || victim.getTags()
                .contains(YoungbloodChallenge.MEMBER_TAG)
        ) {
            return;
        }

        if (
            victim instanceof Yautja yautja && (yautja.isHunter() || yautja.getTags()
                .contains(com.predator.common.gameplay.hunt.HuntDirector.DEATH_SQUAD_TAG))
        ) {
            // A hunt pays (or costs) its own way, in HuntDirector.
            return;
        }

        if (victim instanceof WorshipperEntity worshipper) {
            if (witnessed(level, killer, victim)) {
                var clan = YautjaClan.of(worshipper);
                ClanReputation.spread(killer, clan == null ? YautjaClan.JUNGLE : clan, WORSHIPPER_LOSS, "killed a worshipper");
            }

            return;
        }

        if (isVillagerOrColonist(victim)) {
            if (witnessed(level, killer, victim)) {
                // Named separately so a colonist isn't reported as a villager.
                var who = victim instanceof AbstractVillager
                    ? victim instanceof net.minecraft.world.entity.npc.WanderingTrader ? "a wandering trader" : "a villager"
                    : "a colonist";
                // A tenth of 25 is 2.5; gains round down and penalties round up (ClanReputation.rounded), so 3.
                ClanReputation.all(killer, ClanReputation.rounded(VILLAGER_LOSS / 10.0D), "", 0, "killed " + who);
            }

            return;
        }

        if (victim instanceof Mob mob && defendsWorshipper(level, mob)) {
            ClanReputation.capped(killer, YautjaClan.JUNGLE, DEFEND_EACH, "defend", DEFEND_DAILY, "defended worshippers");
        }

        var worthy = victim.getType().is(XENOMORPHS) || (victim instanceof Enemy && victim.getMaxHealth() >= WORTHY_HEALTH);

        if (worthy) {
            var amount = Math.max(2, Math.min(10, ClanReputation.rounded(victim.getMaxHealth() / 10.0D)));
            ClanReputation.all(killer, amount, "worthy", WORTHY_DAILY, "worthy kill");
        }
    }

    /** Each trade with a worshipper: Jungle clan rep, and every third trade a little with every clan. */
    public static void onTrade(ServerPlayer player) {
        ClanReputation.capped(player, YautjaClan.JUNGLE, TRADE_EACH, "trade", TRADE_DAILY, "trade");
        ClanReputation.useToday(player, "trades", 1);

        if (ClanReputation.usedToday(player, "trades") % 3 == 0) {
            ClanReputation.all(player, TRADE_GENERAL_EACH, "trade_general", TRADE_GENERAL_DAILY, "trade");
        }
    }

    /** Shackling a yautja counts as capturing one. Bad bloods, which would be exempt, are not in the game yet. */
    public static void onYautjaCaptured(ServerPlayer player, Yautja yautja) {
        var clan = YautjaClan.of(yautja);
        ClanReputation.change(player, clan == null ? YautjaClan.JUNGLE : clan, CAPTURE_LOSS, "captured a yautja");
    }

    public static void onHuntWon(ServerPlayer player, int rung) {
        ClanReputation.spread(player, YautjaClan.JUNGLE, HUNT_WON[Math.max(0, Math.min(HUNT_WON.length - 1, rung))], "hunt won");
    }

    public static void onHuntLost(ServerPlayer player) {
        ClanReputation.change(player, YautjaClan.JUNGLE, HUNT_LOST, "hunt lost");
    }

    /** {@return whether this stack is a cleaned skull: a xeno skull or boss trophy, or a vanilla skeleton skull} */
    public static boolean isCleanedSkull(ItemStack stack) {
        if (stack.getItem() instanceof XenoSkullItem skull) {
            return skull.caste() != null && skull.caste().kind() != XenoSkullCaste.Kind.HEAD;
        }

        return stack.is(Items.SKELETON_SKULL) || stack.is(Items.WITHER_SKELETON_SKULL);
    }

    /**
     * A cleaned skull offered at an Offering Altar, {@code ALTAR_DAILY} a day. It rests on the altar (consumed the next
     * day, see OfferingAltarBlockEntity) and the rep is given now. {@return whether the altar took it}
     */
    public static boolean offer(
        ServerLevel level,
        com.predator.common.gameplay.wright.piece.OfferingAltarBlockEntity altar,
        ServerPlayer player,
        ItemStack stack
    ) {
        var pos = altar.getBlockPos();

        if (altar.holdsOffering()) {
            player.displayClientMessage(Component.literal("The altar already holds an offering. It is taken at the next day."), true);
            return false;
        }

        if (ClanReputation.usedToday(player, "altar") >= ALTAR_DAILY) {
            player.displayClientMessage(Component.literal("The altar has taken its offerings for today."), true);
            return false;
        }

        altar.place(stack, com.predator.common.gameplay.wright.piece.OfferingAltarBlockEntity.today(level));

        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }

        ClanReputation.useToday(player, "altar", 1);
        ClanReputation.change(player, YautjaClan.JUNGLE, ALTAR_EACH, "altar offering");
        level.playSound(null, pos, SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 1.0F, 0.8F);
        level.sendParticles(ParticleTypes.SOUL, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 12, 0.25, 0.2, 0.25, 0.02);
        return true;
    }

    private static boolean isVillagerOrColonist(LivingEntity entity) {
        return entity instanceof AbstractVillager || COLONIST.equals(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()));
    }

    /** A mob after a worshipper: targeting one, or the last thing to hurt one close by. */
    private static boolean defendsWorshipper(ServerLevel level, Mob mob) {
        if (mob.getTarget() instanceof WorshipperEntity) {
            return true;
        }

        return !level.getEntitiesOfClass(WorshipperEntity.class, mob.getBoundingBox().inflate(16.0), w -> w.getLastHurtByMob() == mob)
            .isEmpty();
    }

    /** Counts inside a village structure, or in view of a worshipper, villager, colonist or yautja within 32 blocks. */
    private static boolean witnessed(ServerLevel level, ServerPlayer killer, LivingEntity victim) {
        if (level.structureManager().getStructureWithPieceAt(victim.blockPosition(), StructureTags.VILLAGE).isValid()) {
            return true;
        }

        return !level.getEntitiesOfClass(
            LivingEntity.class,
            killer.getBoundingBox().inflate(WITNESS_RANGE),
            e -> e != victim && e.isAlive() && isWitness(e) && e.hasLineOfSight(killer)
        ).isEmpty();
    }

    private static boolean isWitness(@Nullable LivingEntity entity) {
        return entity instanceof WorshipperEntity || entity instanceof Yautja || isVillagerOrColonist(entity);
    }
}
