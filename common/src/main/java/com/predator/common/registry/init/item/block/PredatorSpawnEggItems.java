package com.predator.common.registry.init.item.block;

import com.blib.api.common.registry.v1.BLibHolder;
import com.blib.api.common.registry.v1.BLibRegistry;
import com.predator.Predator;
import com.predator.common.gameplay.entity.living.yautja.YautjaClass;
import com.predator.common.registry.init.PredatorEntityTypes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.CustomData;

public class PredatorSpawnEggItems {

    public static final BLibRegistry<Item> REGISTRY = Predator.MOD.registries().create(BuiltInRegistries.ITEM);

    /**
     * ⚠ The path here is the ENTITY name, not the item name — {@link #create} appends {@code _spawn_egg}. It must track
     * the entity type id: the entity became {@code yautja_jungle} but this was left as {@code yautja}, so the item
     * stayed {@code avp_predator:yautja_spawn_egg} while the migration rewrote saved stacks to
     * {@code yautja_jungle_spawn_egg} — an id nothing registered. The model generator iterates this registry, so it
     * kept emitting the old name and the egg rendered as a missing texture, creative tab icon included.
     */
    public static final BLibHolder<SpawnEggItem> YAUTJA_SPAWN_EGG =
        create("yautja_jungle", PredatorEntityTypes.YAUTJA);

    /**
     * Nov 23 - one egg per yautja class. [stated] "the eggs should have place holders for now i would say tint them
     * different colors for now" - each uses a tinted copy of the Jungle egg's face until the real art is made.
     * <p>
     * ⚠ The classic {@link #YAUTJA_SPAWN_EGG} above stays the BLOODED egg, unchanged, so stacks players already hold
     * keep working. These all spawn the same entity type; the egg's entity data carries {@code SpawnClass}, which the
     * yautja reads after it spawns (Yautja#readAdditionalSaveData) and becomes that class.
     */
    public static final BLibHolder<SpawnEggItem> YAUTJA_UNBLOODED_SPAWN_EGG = createYautja(YautjaClass.UNBLOODED);

    public static final BLibHolder<SpawnEggItem> YAUTJA_YOUNGBLOOD_SPAWN_EGG = createYautja(YautjaClass.YOUNGBLOOD);

    public static final BLibHolder<SpawnEggItem> YAUTJA_ELITE_SPAWN_EGG = createYautja(YautjaClass.ELITE);

    public static final BLibHolder<SpawnEggItem> YAUTJA_ELDER_SPAWN_EGG = createYautja(YautjaClass.ELDER);

    public static final BLibHolder<SpawnEggItem> YAUTJA_CLAN_LEADER_SPAWN_EGG = createYautja(YautjaClass.CLAN_LEADER);

    public static final BLibHolder<SpawnEggItem> YAUTJA_ANCIENT_SPAWN_EGG = createYautja(YautjaClass.ANCIENT);

    /** The first Champion. [stated] "named with their own spawn eggs". */
    public static final BLibHolder<SpawnEggItem> YAUTJA_WOLF_SPAWN_EGG = createYautja(YautjaClass.WOLF);

    /** Nov 8 - [stated] spawn eggs drawn as faces: the bare worshipper face, and the masked warrior. */
    public static final BLibHolder<SpawnEggItem> WORSHIPPER_SPAWN_EGG = create("worshipper", PredatorEntityTypes.WORSHIPPER);

    public static final BLibHolder<SpawnEggItem> WARRIOR_SPAWN_EGG = create("worshipper_warrior", PredatorEntityTypes.WORSHIPPER_WARRIOR);

    private static <E extends Mob> BLibHolder<SpawnEggItem> create(String path, BLibHolder<EntityType<E>> holder) {
        return REGISTRY.createHolder(
            path + "_spawn_egg",
            Predator.MOD.factories().createSpawnEggSupplier(holder, 0xFFFFFF, 0xFFFFFF, new Item.Properties())
        );
    }

    /** Item id {@code yautja_<class>_spawn_egg}, e.g. yautja_elder_spawn_egg. */
    private static BLibHolder<SpawnEggItem> createYautja(YautjaClass yautjaClass) {
        var data = new CompoundTag();

        // ⚠ The id is required: the item's entity_data component is written with an id, and a spawn egg reads it to
        // decide what to spawn. It names the same yautja entity the classic egg spawns.
        data.putString("id", "avp_predator:yautja_jungle");
        data.putString("SpawnClass", yautjaClass.serializedName());

        return REGISTRY.createHolder(
            "yautja_" + yautjaClass.serializedName() + "_spawn_egg",
            Predator.MOD.factories()
                .createSpawnEggSupplier(
                    PredatorEntityTypes.YAUTJA,
                    0xFFFFFF,
                    0xFFFFFF,
                    new Item.Properties().component(DataComponents.ENTITY_DATA, CustomData.of(data))
                )
        );
    }

    public static void initialize() {
        REGISTRY.registerAll();
    }
}
