package com.predator.client.compat;

import com.blib.api.client.viewer.v1.BLibViewers;
import com.blib.api.client.viewer.v1.ViewerCategory;
import com.blib.api.client.viewer.v1.ViewerPage;
import com.blib.api.client.viewer.v1.ViewerSlot;
import com.predator.Predator;
import com.predator.common.gameplay.wright.WrightBlocks;
import com.predator.common.gameplay.wright.WrightCatalog;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * The Wright Table tab in JEI, REI and EMI (through BLib's viewer pages): one page per design, its materials in, the
 * piece out, the Wright Table as the workstation.
 * <p>
 * Built from {@link WrightCatalog}, so every later phase's designs appear here with no change to this class.
 */
public final class WrightViewerPages {

    public static final ResourceLocation CATEGORY = ResourceLocation.fromNamespaceAndPath(Predator.MOD_ID, "wright_table");

    private WrightViewerPages() {}

    public static void register() {
        BLibViewers.registerCategory(
            new ViewerCategory(
                CATEGORY,
                Component.literal("Wright Table"),
                () -> new ItemStack(WrightBlocks.WRIGHT_TABLE.get()),
                () -> List.of(new ItemStack(WrightBlocks.WRIGHT_TABLE.get()))
            )
        );
        BLibViewers.registerPages(WrightViewerPages::pages);

        // Nov 7 - the Gatherer Station: per colour, 4 dyes ground in the mortar (250 mb each) fill one bucket.
        BLibViewers.registerCategory(
            new ViewerCategory(
                GATHERER,
                Component.literal("Gatherer Station"),
                () -> new ItemStack(com.predator.common.gameplay.gatherer.GathererBlocks.GATHERER_STATION.get()),
                () -> List.of(new ItemStack(com.predator.common.gameplay.gatherer.GathererBlocks.GATHERER_STATION.get()))
            )
        );
        BLibViewers.registerPages(WrightViewerPages::gathererPages);

        // Nov 8 - the Armorer Table: its catalog of horse and dog armour, the same page shape as the Wright Table.
        BLibViewers.registerCategory(
            new ViewerCategory(
                ARMORER,
                Component.literal("Armorer Table"),
                () -> new ItemStack(com.predator.common.gameplay.wright.WrightBlocks.ARMORER_TABLE.get()),
                () -> List.of(new ItemStack(com.predator.common.gameplay.wright.WrightBlocks.ARMORER_TABLE.get()))
            )
        );
        BLibViewers.registerPages(WrightViewerPages::armorerPages);

        // Nov 8 - the Mason Table: the 40 statues (a page per replica for the five weapon statues).
        BLibViewers.registerCategory(
            new ViewerCategory(
                MASON,
                Component.literal("Mason Table"),
                () -> new ItemStack(com.predator.common.gameplay.wright.WrightBlocks.MASON_TABLE.get()),
                () -> List.of(new ItemStack(com.predator.common.gameplay.wright.WrightBlocks.MASON_TABLE.get()))
            )
        );
        BLibViewers.registerPages(WrightViewerPages::masonPages);
        // Nov 8 - setting up an arena.
        info(
            "arena",
            () -> List.of(
                new ItemStack(com.predator.common.gameplay.arena.ArenaBlocks.ARENA_ALTAR.get()),
                new ItemStack(com.predator.common.gameplay.arena.ArenaBlocks.ARENA_TOTEM.get())
            ),
            List.of(
                Component.literal("Arena").withStyle(ChatFormatting.BOLD),
                Component.literal(
                    "Place the Arena Altar with its steps facing the area that will be the arena, and place 3 to 16 Arena Totems around it as the border (at most 64 blocks across)."
                ),
                Component.literal(
                    "Right-click the altar's right brazier, then each totem in order (click one again to take it back out), then the left brazier: the flames turn green and the arena is complete."
                ),
                Component.literal(
                    "Fighting a worshipper inside an arena does not anger the village. Breaking a totem or the altar undoes the arena."
                )
            )
        );
        // Nov 8 - the hearths cook like a campfire.
        info(
            "hearth_cooking",
            () -> List.of(
                new ItemStack(com.predator.common.gameplay.wright.piece.StonePieces.CLAY_HEARTH.get()),
                new ItemStack(com.predator.common.gameplay.wright.piece.StonePieces.HEARTH_MANTEL.get())
            ),
            List.of(
                Component.literal("Hearth Cooking").withStyle(ChatFormatting.BOLD),
                Component.literal(
                    "The clay hearth and hearth mantel cook anything a campfire can, in the same time: right-click with the food to put it on."
                ),
                Component.literal(
                    "The clay hearth holds four on its spit, turning as they roast; the mantel two on its grate. Cooked food pops out in front."
                )
            )
        );
        // Nov 29 - the offering altar takes a cleaned skull for clan reputation.
        info(
            "offering_altar",
            () -> List.of(new ItemStack(com.predator.common.gameplay.wright.piece.StonePieces.OFFERING_ALTAR.get())),
            List.of(
                Component.literal("Offering Altar").withStyle(ChatFormatting.BOLD),
                Component.literal(
                    "Right-click with a cleaned skull to offer it to the Jungle Clan: 15 reputation, up to 4 offerings a day."
                ),
                Component.literal("The skull rests on the altar until the next day, when the clan takes it. One skull at a time."),
                Component.literal("An offered skull belongs to the clan: breaking the altar does not give it back.")
            )
        );
        // Nov 10 - the sacrificial altar binds victims (moved from the sarcophagus, which is storage with a sliding
        // lid).
        info(
            "sacrificial_altar",
            () -> List.of(new ItemStack(com.predator.common.gameplay.wright.piece.StonePieces.byId("sacrificial_altar"))),
            List.of(
                Component.literal("Sacrificial Altar").withStyle(ChatFormatting.BOLD),
                Component.literal("The altar places in eight directions: face between two directions to set it diagonally."),
                Component.literal(
                    "Lead a worshipper, the Chosen or a villager to it and right-click the altar: they are laid along it, bound, and your lead comes back."
                ),
                Component.literal("A bound victim cannot move. Facehuggers smell one from 32 blocks and go for it before anyone else."),
                Component.literal("Sneak and right-click with an empty hand to release them. Breaking the altar releases them too.")
            )
        );
        // Nov 10 - the ovomorph pedestal: the egg goes in, redstone raises it to the sacrifice.
        info(
            "ovomorph_pedestal",
            () -> List.of(new ItemStack(com.predator.common.gameplay.pedestal.PedestalBlocks.OVOMORPH_PEDESTAL.get())),
            List.of(
                Component.literal("Ovomorph Pedestal").withStyle(ChatFormatting.BOLD),
                Component.literal(
                    "Made at the Wright Table (Temple). Takes a 3x3 space, centred where you place it, and faces any of eight directions."
                ),
                Component.literal(
                    "With avp_alien installed: tie an ovomorph shut with a lead or capture cord, pick it up, and right-click the closed pedestal to place it inside."
                ),
                Component.literal(
                    "Power any block of the pedestal with redstone - a redstone block under it, a lever or dust beside it: the lid slides open, the lift raises the egg to the top, and the egg is untied - its lead or cord drops beside it."
                ),
                Component.literal(
                    "Cut the power and the lift lowers and the lid closes. Breaking the pedestal lets a held egg out, still tied."
                )
            )
        );
        // Nov 8 - furniture that does something.
        info(
            "furniture_uses",
            () -> java.util.stream.Stream.of(
                "hand_drum",
                "ritual_drum",
                "war_drum",
                "bone_flute",
                "parrot_perch",
                "bird_cage",
                "incense_burner",
                "smoke_bowl"
            )
                .map(id -> new ItemStack(com.predator.common.gameplay.wright.piece.StonePieces.byId(id)))
                .toList(),
            List.of(
                Component.literal("Furniture You Can Use").withStyle(ChatFormatting.BOLD),
                Component.literal(
                    "Drums and the bone flute play when clicked with an empty hand. The war drum is deep and carries far; the flute plays notes of one scale, so clicks make a tune."
                ),
                Component.literal(
                    "Click a parrot perch or bird cage with a parrot on your shoulder and it hops on and sits. Click the cage again to let it out; click a perched parrot to make it stand."
                ),
                Component.literal("The incense burner sends up thin wisps and the smoke bowl a slow column of smoke.")
            )
        );
        // Nov 8 - the dyeable furniture.
        info(
            "dyeable_furniture",
            () -> com.predator.common.gameplay.wright.piece.StonePieces.ALL.stream()
                .filter(holder -> holder.get() instanceof com.predator.common.gameplay.wright.piece.DyeablePieceBlock)
                .map(holder -> new ItemStack(holder.get()))
                .toList(),
            List.of(
                Component.literal("Dyeable Furniture").withStyle(ChatFormatting.BOLD),
                Component.literal(
                    "The woven rug, prayer mat, shaman's mat, floor cushions, flower bundle, reed mat bed, hammock, banner pole and market stall take any of the 16 dyes."
                ),
                Component.literal(
                    "Right-click with a dye, a dye bucket, or let dye liquid touch it. Only the cloth changes; borders, stripes, gold, wood and rope keep their colours."
                ),
                Component.literal("On the flower bundle the dye colours the petals; the leaves and the wooden frame stay as they are."),
                Component.literal(
                    "It keeps its colour when mined. Use the item on a water cauldron to wash it back to its natural colours."
                )
            )
        );
        info(
            "statues",
            () -> com.predator.common.registry.init.item.PredatorBlockItems.STATUE_ITEMS.stream()
                .map(holder -> new ItemStack(holder.get()))
                .toList(),
            List.of(
                Component.literal("Mason Statues").withStyle(ChatFormatting.BOLD),
                Component.literal(
                    "Made at the Mason Table from grey and red polished village stone. 1x1 or 2x2 across, 1 to 4 blocks tall; it needs all its space free to place."
                ),
                Component.literal("Right-click with an empty hand to mirror it, so a pair can flank a doorway."),
                Component.literal("Face between two directions while placing to set it diagonally: eight directions in all."),
                Component.literal(
                    "Five statues hold a weapon: pick STONE, IRON or GOLD on the Mason Table. The statue stays stone; the weapon is the replica. It keeps its replica when mined."
                ),
                Component.literal("Mine with a pickaxe; any part breaks the whole statue, which drops once.")
            )
        );

        // Nov 8 - the other workstations' abilities, as info pages on what they use and make.
        info("metalsmith_sharpening", () -> {
            var stacks = new ArrayList<ItemStack>();
            stacks.add(new ItemStack(com.predator.common.gameplay.wright.WrightBlocks.METALSMITH_TABLE.get()));
            for (var edge : com.predator.common.gameplay.workstation.sharpen.Sharpening.Edge.values()) {
                stacks.add(new ItemStack(edge.material()));
            }
            return stacks;
        },
            List.of(
                Component.literal("Metalsmith Table - Sharpening").withStyle(ChatFormatting.BOLD),
                Component.literal(
                    "Put any melee weapon (vanilla or another mod's) in WEAPON and an edge material in EDGE, then HONE. One material per hone."
                ),
                Component.literal("Flint +1 damage for 32 hits. Iron ingot +1.5 for 64. Diamond +2 for 96. Veritanium shard +3 for 128."),
                Component.literal("The edge wears with each hit and is gone after the last. Honing again replaces it; edges never stack."),
                Component.literal("A village Metalsmith keeps the warriors' spears honed with flint.")
            )
        );
        info(
            "hunters_feast",
            () -> List.of(
                new ItemStack(com.predator.common.gameplay.wright.piece.StonePieces.byId("butcher_block")),
                new ItemStack(com.predator.common.registry.init.item.PredatorBlockItems.HUNTERS_FEAST.get()),
                new ItemStack(net.minecraft.world.item.Items.COOKED_BEEF),
                new ItemStack(net.minecraft.world.item.Items.COOKED_PORKCHOP),
                new ItemStack(net.minecraft.world.item.Items.COOKED_MUTTON),
                new ItemStack(net.minecraft.world.item.Items.COOKED_CHICKEN),
                new ItemStack(net.minecraft.world.item.Items.COOKED_RABBIT),
                new ItemStack(net.minecraft.world.item.Items.COOKED_COD),
                new ItemStack(net.minecraft.world.item.Items.COOKED_SALMON)
            ),
            List.of(
                Component.literal("Butcher Block - Hunter's Feast").withStyle(ChatFormatting.BOLD),
                Component.literal("Up to three DIFFERENT cooked meats, 3 of each, and a jungle slab as the plate. COOK makes the feast."),
                Component.literal(
                    "Beef: 2 extra hearts. Pork: regeneration. Mutton: resistance. Chicken: speed. Rabbit: jump boost. Cod or salmon: water breathing."
                ),
                Component.literal(
                    "Place the platter; anyone can eat from it. Each serving gives every buff of its meats for 5 minutes, and a little food. 8 servings."
                )
            )
        );
        info("spirit_binding", () -> {
            var stacks = new ArrayList<ItemStack>();
            stacks.add(new ItemStack(com.predator.common.gameplay.wright.piece.StonePieces.byId("spirit_totem")));
            stacks.add(new ItemStack(com.predator.common.registry.init.item.PredatorItems.PET_TOTEM.get()));
            net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(
                com.predator.common.gameplay.workstation.spirit.PetSpirits.DOG_TAG
            )
                .ifPresent(tag -> stacks.add(new ItemStack(tag)));
            return stacks;
        },
            List.of(
                Component.literal("Spirit Totem - Spirit Binding").withStyle(ChatFormatting.BOLD),
                Component.literal(
                    "A tamed pet that dies leaves a Pet Totem holding it - name, collar, armour, saddle and chest. Its gear goes into the totem, not on the ground."
                ),
                Component.literal(
                    "Put the totem in SOUL and 1 gold ingot in GIFT, then CALL BACK: the pet returns healed, still its owner's."
                ),
                Component.literal("With avp_human: any dog tag and 4 gold ingots bring a new USCM marine who serves you.")
            )
        );
        info(
            "tracker_bounties",
            () -> List.of(
                new ItemStack(com.predator.common.gameplay.wright.piece.StonePieces.byId("tracker_table")),
                new ItemStack(net.minecraft.world.item.Items.MAP),
                new ItemStack(com.predator.common.registry.init.item.PredatorItems.BOUNTY_MAP.get())
            ),
            List.of(
                Component.literal("Tracker Table - Bounties").withStyle(ChatFormatting.BOLD),
                Component.literal(
                    "Put an empty map in the table to see three bounties, like an enchanting table. Click one to turn the map into its Bounty Map."
                ),
                Component.literal(
                    "Your Jungle Clan rank sets the tier: tier 1 at Prey and Marked, tier 2 at Worthy and Honored, tier 3 at Proven and above."
                ),
                Component.literal("Kills count anywhere while you carry the map. The last kill pays the honor and uses the map up."),
                Component.literal(
                    "Bounties pay 25 to 150 honor. You can take 5 a day; the table shows how many are left. Maps you already hold still pay."
                )
            )
        );

        // Nov 7 - how skulls and stands are made and used. The cooking recipes themselves show on the furnace and
        // blast furnace tabs (only when avp_alien is installed, since the heads come from it).
        BLibViewers.registerInfo(
            new com.blib.api.client.viewer.v1.ViewerInfo(
                ResourceLocation.fromNamespaceAndPath(Predator.MOD_ID, "info/xeno_skulls"),
                () -> com.predator.common.registry.init.item.PredatorBlockItems.XENO_SKULL_ITEMS.values()
                    .stream()
                    .map(holder -> new ItemStack(holder.get()))
                    .toList(),
                List.of(
                    Component.literal("Xenomorph Skulls").withStyle(ChatFormatting.BOLD),
                    Component.literal(
                        "Cook a xenomorph head from avp_alien in a furnace or blast furnace (or their electric versions) to boil it down to the skull."
                    ),
                    Component.literal(
                        "Every strain makes its caste's skull. Boiler heads make a drone skull and burster heads a runner skull."
                    ),
                    Component.literal("Place a skull on the floor, on a wall, or on a skull stand of its size.")
                )
            )
        );
        // Nov 29 - the boss heads and trophies, and what other mob heads and skulls turn into.
        BLibViewers.registerInfo(
            new com.blib.api.client.viewer.v1.ViewerInfo(
                ResourceLocation.fromNamespaceAndPath(Predator.MOD_ID, "info/boss_trophies"),
                () -> java.util.Arrays.stream(com.predator.common.gameplay.wright.skull.XenoSkullCaste.values())
                    .filter(caste -> caste.kind() != com.predator.common.gameplay.wright.skull.XenoSkullCaste.Kind.XENO_SKULL)
                    .map(
                        caste -> new ItemStack(com.predator.common.registry.init.item.PredatorBlockItems.XENO_SKULL_ITEMS.get(caste).get())
                    )
                    .toList(),
                List.of(
                    Component.literal("Boss Heads and Trophies").withStyle(ChatFormatting.BOLD),
                    Component.literal(
                        "Cook a Warden, Elder Guardian or Ravager Beast head in a furnace or blast furnace to clean it into its trophy. A Dragon Head cooks into the Ender Dragon Trophy. The Wither drops its trophy directly."
                    ),
                    Component.literal("Boss heads can be worn like a mob head. Trophies go on the floor, on a wall or on a skull stand."),
                    Component.literal(
                        "Zombie, creeper, piglin and player heads cook into a Skeleton Skull. A Skeleton Skull or Wither Skeleton Skull breaks down into 6 bone meal, and a Creeper Head into 6 gunpowder."
                    ),
                    Component.literal("Head Drops").withStyle(ChatFormatting.BOLD),
                    Component.literal(
                        "A mob with a head drops it 2.5% of the time when a player kills it. A melee kill with a Trophy Hunter sword or axe makes it 30%."
                    ),
                    Component.literal(
                        "The Warden, Elder Guardian and Ravager always drop their head, and the Wither its trophy. The Ender Dragon always drops a Dragon Head, on the rim of the exit portal."
                    ),
                    Component.literal(
                        "Players drop their own head with their skin. Xenomorphs drop theirs too, on top of explosions and a Ravager's claws. Arena mobs drop none."
                    )
                )
            )
        );
        // Nov 29 - Veritanium Shackles.
        BLibViewers.registerInfo(
            new com.blib.api.client.viewer.v1.ViewerInfo(
                ResourceLocation.fromNamespaceAndPath(Predator.MOD_ID, "info/veritanium_shackles"),
                () -> List.of(new ItemStack(com.predator.common.registry.init.item.PredatorItems.VERITANIUM_SHACKLES.get())),
                List.of(
                    Component.literal("Veritanium Shackles").withStyle(ChatFormatting.BOLD),
                    Component.literal(
                        "Right-click a creature to bind it. A bound creature cannot attack, does not move on its own and never despawns, but it can still be hurt and killed."
                    ),
                    Component.literal(
                        "Lead it with a lead, a capture cord or a capture chain. Sneak and right-click it with an empty hand to free it and get the shackles back."
                    ),
                    Component.literal(
                        "Players cannot be bound, and anything praetorian size or larger (crushers too) is too large. Small creatures are too small: babies, chickens and anything their size, ovomorphs, facehuggers, chestbursters and adolescents."
                    ),
                    Component.literal(
                        "A yautja must be under 10% health with its mask broken, and Hunters can never be caught."
                    ),
                    Component.literal("Shackles cannot be crafted. A bound creature that dies drops them.")
                )
            )
        );
        // Nov 7 - dye buckets, the dye liquid and dye cauldrons.
        BLibViewers.registerInfo(
            new com.blib.api.client.viewer.v1.ViewerInfo(
                ResourceLocation.fromNamespaceAndPath(Predator.MOD_ID, "info/dye_buckets"),
                () -> com.predator.common.gameplay.dye.DyeItems.buckets()
                    .stream()
                    .map(holder -> new ItemStack(holder.get()))
                    .toList(),
                List.of(
                    Component.literal("Dye Buckets").withStyle(ChatFormatting.BOLD),
                    Component.literal(
                        "64 uses. Right-click a dyeable block (wool, glass, terracotta, concrete, candles...) to recolour it for 1 use."
                    ),
                    Component.literal("A full, unused bucket pours its dye liquid, or fills an empty cauldron. A used bucket cannot pour."),
                    Component.literal("Counts as its colour's dye in any recipe, for 1 use. The last use leaves an empty bucket."),
                    Component.literal("Dye liquid flows like water but never makes new sources, and recolours dyeable blocks it touches."),
                    Component.literal(
                        "Dye cauldron: dip a dyeable item or leather armour to recolour it (1 level). An empty bucket takes a full cauldron back."
                    )
                )
            )
        );
        BLibViewers.registerInfo(
            new com.blib.api.client.viewer.v1.ViewerInfo(
                ResourceLocation.fromNamespaceAndPath(Predator.MOD_ID, "info/skull_stands"),
                () -> com.predator.common.registry.init.item.PredatorBlockItems.SKULL_STAND_ITEMS.stream()
                    .map(holder -> new ItemStack(holder.get()))
                    .toList(),
                List.of(
                    Component.literal("Skull Stands").withStyle(ChatFormatting.BOLD),
                    Component.literal(
                        "Right-click a stand holding a skull of its size to mount it; right-click with an empty hand to take it back."
                    ),
                    Component.literal("Small: runner, drone, warrior, prowler, spitter, carrier."),
                    Component.literal("Medium: ravager, razor claw, praetorian, crusher, chrysalis, predalien."),
                    Component.literal("Large: harbinger, queen, empress.")
                )
            )
        );
    }

    public static final ResourceLocation GATHERER = ResourceLocation.fromNamespaceAndPath(Predator.MOD_ID, "gatherer_station");

    public static final ResourceLocation ARMORER = ResourceLocation.fromNamespaceAndPath(Predator.MOD_ID, "armorer_table");

    private static void info(String id, java.util.function.Supplier<List<ItemStack>> stacks, List<Component> lines) {
        BLibViewers.registerInfo(
            new com.blib.api.client.viewer.v1.ViewerInfo(
                ResourceLocation.fromNamespaceAndPath(Predator.MOD_ID, "info/" + id),
                stacks,
                lines
            )
        );
    }

    public static final ResourceLocation MASON = ResourceLocation.fromNamespaceAndPath(Predator.MOD_ID, "mason_table");

    private static List<ViewerPage> masonPages() {
        var pages = new ArrayList<ViewerPage>();
        var kind = com.predator.common.gameplay.wright.CatalogKind.MASON;

        for (var design : com.predator.common.gameplay.wright.MasonCatalog.designs()) {
            var replicas = kind.hasReplicas(design) ? new int[] { 0, 1, 2 } : new int[] { 1 };

            for (var replica : replicas) {
                var inputs = new ArrayList<ViewerSlot>();

                for (var cost : kind.costs(design, replica)) {
                    inputs.add(ViewerSlot.of(cost.stack()));
                }

                var statue = com.predator.common.gameplay.wright.MasonCatalog.kind(design);
                pages.add(
                    new ViewerPage(
                        MASON,
                        inputs,
                        List.of(ViewerSlot.of(kind.result(design, replica))),
                        List.of(
                            Component.literal("Mason Table statue, " + statue.footprint().toLowerCase(java.util.Locale.ROOT)),
                            Component.literal(
                                kind.hasReplicas(design)
                                    ? "Weapon: " + com.predator.common.gameplay.statue.StatueReplica.byIndex(replica).id()
                                    : "Paid when it finishes"
                            ).withStyle(ChatFormatting.DARK_GRAY)
                        ),
                        com.predator.common.gameplay.wright.MasonCatalog.CRAFT_TICKS
                    )
                );
            }
        }

        return pages;
    }

    private static List<ViewerPage> armorerPages() {
        var pages = new ArrayList<ViewerPage>();

        for (var design : com.predator.common.gameplay.wright.ArmorerCatalog.designs()) {
            var inputs = new ArrayList<ViewerSlot>();

            for (var cost : design.costs()) {
                inputs.add(ViewerSlot.of(cost.stack()));
            }

            pages.add(
                new ViewerPage(
                    ARMORER,
                    inputs,
                    List.of(ViewerSlot.of(design.result())),
                    List.of(
                        Component.literal("Armorer Table: " + design.footprint().toLowerCase(java.util.Locale.ROOT) + " armour"),
                        Component.literal(String.join(", ", com.predator.common.gameplay.wright.ArmorerCatalog.stats(design)))
                            .withStyle(ChatFormatting.DARK_GRAY)
                    ),
                    com.predator.common.gameplay.wright.ArmorerCatalog.CRAFT_TICKS
                )
            );
        }

        return pages;
    }

    private static List<ViewerPage> gathererPages() {
        var pages = new ArrayList<ViewerPage>();
        var per = com.predator.common.gameplay.gatherer.GathererStationBlockEntity.MB_PER_BUCKET
            / com.predator.common.gameplay.gatherer.GathererStationBlockEntity.MB_PER_DYE;

        for (var color : net.minecraft.world.item.DyeColor.values()) {
            pages.add(
                new ViewerPage(
                    GATHERER,
                    List.of(
                        ViewerSlot.of(new ItemStack(net.minecraft.world.item.DyeItem.byColor(color), per)),
                        ViewerSlot.of(new ItemStack(net.minecraft.world.item.Items.BUCKET))
                    ),
                    List.of(ViewerSlot.of(new ItemStack(com.predator.common.gameplay.dye.DyeItems.bucket(color).get()))),
                    List.of(
                        Component.literal(per + " dyes ground = 1000 mb"),
                        Component.literal("Crucible holds 4000 mb, one colour").withStyle(ChatFormatting.DARK_GRAY)
                    ),
                    per * com.predator.common.gameplay.gatherer.GathererStationBlockEntity.GRIND_TICKS
                )
            );
        }

        return pages;
    }

    private static List<ViewerPage> pages() {
        var pages = new ArrayList<ViewerPage>();

        for (var design : WrightCatalog.designs()) {
            var inputs = new ArrayList<ViewerSlot>();

            for (var cost : design.costs()) {
                inputs.add(ViewerSlot.of(cost.stack()));
            }

            pages.add(
                new ViewerPage(
                    CATEGORY,
                    inputs,
                    List.of(ViewerSlot.of(design.result())),
                    List.of(
                        Component.literal("Wright Table furniture"),
                        Component.literal("Paid when each piece finishes").withStyle(ChatFormatting.DARK_GRAY)
                    ),
                    WrightCatalog.CRAFT_TICKS
                )
            );
        }

        return pages;
    }
}
