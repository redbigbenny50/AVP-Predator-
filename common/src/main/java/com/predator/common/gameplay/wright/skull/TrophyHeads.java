package com.predator.common.gameplay.wright.skull;

import com.blib.api.common.dismemberment.v1.Dismemberable;
import com.blib.api.common.dismemberment.v1.LimbCategories;
import com.blib.api.common.dismemberment.v1.LimbDefinitionRegistry;
import com.predator.PredatorResources;
import com.predator.common.gameplay.arena.ArenaFights;
import com.predator.common.registry.init.item.PredatorBlockItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.EndPodiumFeature;
import net.minecraft.world.phys.Vec3;

/**
 * Nov 29 - mob heads on death, and the Trophy Hunter enchantment that raises the chance.
 * <p>
 * [stated] "a mob that can drop a head drops it 30% of the time when killed" with Trophy Hunter, "for axes and swords
 * only", one level; "without it heads drop at the same rate as wither skulls, except the boss heads"; the boss monsters
 * "always drop a head"; "the Ender Dragon drops the Dragon Head every kill"; "Trophy Hunter counts only on a melee kill
 * with the enchanted sword or axe"; "spawner mobs drop heads but arena mobs do not"; villagers, pillagers and witches
 * drop none; players drop their own head with their skin; Trophy Hunter "also works on xenomorph heads", and for
 * xenomorphs this ADDS to the old ways (an explosion or a ravager's claws), which are left as they are.
 * </p>
 * <h2>The rules, in order</h2>
 * <ol>
 * <li>Arena mobs drop nothing here.</li>
 * <li>A mob that has already lost its head (BLib dismemberment: an explosion, a ravager's claws) drops nothing here, so
 * it never gives two heads.</li>
 * <li>The Ender Dragon always drops a Dragon Head, however it died. It is put on the exit portal's bedrock rim, not
 * where the dragon died: the dragon dies in the air, and a head falling from there can land in the void or in the
 * portal (which would carry it to the overworld spawn).</li>
 * <li>Everything else needs a player kill - the same "killed by a player" test vanilla's wither skull uses (hurt by a
 * player in the last 5 seconds), so mob farms with no player do not mint heads.</li>
 * <li>The Warden, Elder Guardian and Ravager always drop their head; the Wither always drops its trophy.</li>
 * <li>Any other mob with a head: 2.5%, or 30% on a Trophy Hunter melee kill. The Wither Skeleton already drops its
 * skull 2.5% from vanilla's own loot table, so here it only gets the top-up that makes a Trophy Hunter kill 30% in all;
 * without the enchantment vanilla alone decides, as before.</li>
 * </ol>
 * Heads that exist: zombie, skeleton, creeper, piglin (vanilla's own, on exactly the mobs vanilla gives them to),
 * players (their own skin), and every avp_alien xenomorph with a head item ({@code <entity>_head}, looked up by name so
 * this needs no avp_alien code) except the empress, whose loot table already always drops hers. avp_human's humans drop
 * theirs from avp_human, by the same rules.
 */
public final class TrophyHeads {

    /** The enchantment, a data pack entry: data/avp_predator/enchantment/trophy_hunter.json. */
    public static final ResourceKey<Enchantment> TROPHY_HUNTER = ResourceKey.create(
        Registries.ENCHANTMENT,
        PredatorResources.location("trophy_hunter")
    );

    /** The wither skull rate, used for every head without Trophy Hunter. */
    public static final float BASE_CHANCE = 0.025F;

    public static final float TROPHY_HUNTER_CHANCE = 0.30F;

    /**
     * The Wither Skeleton's extra roll on a Trophy Hunter kill. Vanilla already rolls 2.5%, so this tops it up to 30%
     * in all: 1 - (1 - 0.025)(1 - x) = 0.30.
     */
    private static final float WITHER_SKELETON_TOP_UP = (TROPHY_HUNTER_CHANCE - BASE_CHANCE) / (1.0F - BASE_CHANCE);

    private static final String AVP_ALIEN = "avp_alien";

    private TrophyHeads() {}

    /**
     * Called once per death, inside the death drops (straight after the mob's own loot), so the head obeys doMobLoot
     * and is part of the drops other mods see.
     */
    public static void dropHeads(ServerLevel level, LivingEntity victim, DamageSource source, boolean killedByPlayer) {
        if (ArenaFights.isArenaMob(victim) || isBeheaded(victim)) {
            return;
        }

        var type = victim.getType();

        if (victim instanceof EnderDragon dragon) {
            dropDragonHead(level, dragon);
            return;
        }

        if (!killedByPlayer) {
            return;
        }

        var bossHead = bossHead(type);

        if (!bossHead.isEmpty()) {
            victim.spawnAtLocation(bossHead);
            return;
        }

        var trophyHunter = isTrophyHunterKill(level, source);

        if (type == EntityType.WITHER_SKELETON) {
            if (trophyHunter && victim.getRandom().nextFloat() < WITHER_SKELETON_TOP_UP) {
                victim.spawnAtLocation(new ItemStack(Items.WITHER_SKELETON_SKULL));
            }

            return;
        }

        var head = headFor(victim);

        if (!head.isEmpty() && victim.getRandom().nextFloat() < (trophyHunter ? TROPHY_HUNTER_CHANCE : BASE_CHANCE)) {
            victim.spawnAtLocation(head);
        }
    }

    /** {@return whether the killing blow was a melee hit by a player holding a Trophy Hunter sword or axe} */
    public static boolean isTrophyHunterKill(ServerLevel level, DamageSource source) {
        // Melee only: the player struck the blow itself. A thrown weapon or an arrow has the projectile as its
        // direct entity, so it does not count.
        if (!(source.getEntity() instanceof Player player) || source.getDirectEntity() != player) {
            return false;
        }

        var holder = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(TROPHY_HUNTER);
        return holder.isPresent() && EnchantmentHelper.getItemEnchantmentLevel(holder.get(), player.getMainHandItem()) > 0;
    }

    private static ItemStack bossHead(EntityType<?> type) {
        XenoSkullCaste caste = null;

        if (type == EntityType.WARDEN) {
            caste = XenoSkullCaste.WARDEN_HEAD;
        } else if (type == EntityType.ELDER_GUARDIAN) {
            caste = XenoSkullCaste.ELDER_GUARDIAN_HEAD;
        } else if (type == EntityType.RAVAGER) {
            caste = XenoSkullCaste.RAVAGER_BEAST_HEAD;
        } else if (type == EntityType.WITHER) {
            caste = XenoSkullCaste.WITHER_TROPHY;
        }

        return caste == null ? ItemStack.EMPTY : new ItemStack(PredatorBlockItems.XENO_SKULL_ITEMS.get(caste).get());
    }

    /** {@return the head this mob can drop, or empty when it has none} */
    private static ItemStack headFor(LivingEntity victim) {
        var type = victim.getType();

        if (type == EntityType.ZOMBIE) {
            return new ItemStack(Items.ZOMBIE_HEAD);
        }

        if (type == EntityType.SKELETON) {
            return new ItemStack(Items.SKELETON_SKULL);
        }

        if (type == EntityType.CREEPER) {
            return new ItemStack(Items.CREEPER_HEAD);
        }

        if (type == EntityType.PIGLIN) {
            return new ItemStack(Items.PIGLIN_HEAD);
        }

        if (victim instanceof Player player) {
            var head = new ItemStack(Items.PLAYER_HEAD);
            // The victim's own profile, skin texture included: vanilla draws the head from it.
            head.set(DataComponents.PROFILE, new ResolvableProfile(player.getGameProfile()));
            return head;
        }

        var id = BuiltInRegistries.ENTITY_TYPE.getKey(type);

        // An empress already drops her head every time from her own loot table (avp_alien's EmpressLootTable), so
        // a roll here would only give her a second one.
        if (AVP_ALIEN.equals(id.getNamespace()) && !id.getPath().endsWith("empress")) {
            // avp_alien names every xenomorph head after its entity: aberrant_drone -> aberrant_drone_head.
            return BuiltInRegistries.ITEM
                .getOptional(ResourceLocation.fromNamespaceAndPath(AVP_ALIEN, id.getPath() + "_head"))
                .map(ItemStack::new)
                .orElse(ItemStack.EMPTY);
        }

        return ItemStack.EMPTY;
    }

    /**
     * {@return whether the mob's head was already taken off} Read the same two ways avp_alien's own "beheaded" check
     * reads it: a detached limb whose id ends in _head, or a detached limb of the HEAD category.
     */
    private static boolean isBeheaded(LivingEntity victim) {
        if (!(victim instanceof Dismemberable dismemberable)) {
            return false;
        }

        var manager = dismemberable.getDismembermentManager();

        if (manager == null || !manager.hasAnyDetached()) {
            return false;
        }

        for (var limbId : manager.getDetachedLimbIds()) {
            if (limbId.getPath().endsWith("_head")) {
                return true;
            }
        }

        for (var definition : LimbDefinitionRegistry.getDefinitions(victim.getType())) {
            if (definition.category().equals(LimbCategories.HEAD) && manager.isDetached(definition)) {
                return true;
            }
        }

        return false;
    }

    /**
     * The Dragon Head, on the exit portal's bedrock rim three blocks east of the pillar, where it can neither fall into
     * the void nor into the portal. A dragon with no fight (summoned elsewhere) drops it where it died.
     */
    private static void dropDragonHead(ServerLevel level, EnderDragon dragon) {
        var item = dragon.spawnAtLocation(new ItemStack(Items.DRAGON_HEAD));

        if (item == null || dragon.getDragonFight() == null) {
            return;
        }

        var rim = level.getHeightmapPos(
            Heightmap.Types.MOTION_BLOCKING,
            EndPodiumFeature.getLocation(dragon.getFightOrigin()).east(3)
        );
        item.setPos(rim.getX() + 0.5D, rim.getY(), rim.getZ() + 0.5D);
        item.setDeltaMovement(Vec3.ZERO);
    }
}
