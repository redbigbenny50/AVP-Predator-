package com.predator.client;

import com.alien.client.render.entity.head.EntityHeadDataCache;
import com.alien.client.render.entity.parasite.attachment.ParasiteHeadAttachmentOffsetDataCache;
import com.blib.api.client.animation.v1.identity.AzIdentityRegistry;
import com.blib.api.client.mod.v1.BLibClientMod;
import com.predator.Predator;
import com.predator.client.cloak.PredatorCloakClientState;
import com.predator.client.effect.PredatorMudClientState;
import com.predator.client.input.keybind.PredatorKeybindingRegistry;
import com.predator.client.network.PredatorClientPacketHandlerRegistry;
import com.predator.client.render.armor.JunglePredatorArmorRenderer;
import com.predator.client.render.block.GauntletBlockRenderer;
import com.predator.client.render.block.TripMineRenderer;
import com.predator.client.render.entity.CombiStickRenderer;
import com.predator.client.render.entity.FirePelletRenderer;
import com.predator.client.render.entity.PlasmaBoltArrowRenderer;
import com.predator.client.render.entity.PlasmaBoltRenderer;
import com.predator.client.render.entity.PlasmaCloudRenderer;
import com.predator.client.render.entity.VeritaniumDartRenderer;
import com.predator.client.render.entity.YautjaRenderer;
import com.predator.client.render.item.BattleaxeItemRenderer;
import com.predator.client.render.item.CombiStickItemRenderer;
import com.predator.client.render.item.GauntletItemRenderer;
import com.predator.client.render.item.SpinningItemRenderer;
import com.predator.client.render.item.TripMineItemRenderer;
import com.predator.client.render.whip.WhipHookRenderer;
import com.predator.client.render.whip.WhipLashRenderer;
import com.predator.client.vision.PredatorVisionPostEffects;
import com.predator.common.registry.init.PredatorBlockEntityTypes;
import com.predator.common.registry.init.PredatorEntityTypes;
import com.predator.common.registry.init.item.PredatorArmorItems;
import com.predator.common.registry.init.item.PredatorBlockItems;
import com.predator.common.registry.init.item.PredatorItems;
import com.predator.compatibility.avp_alien.AVPAlien;
import com.predator.compatibility.avp_alien.PredatorEntityHeadData;
import com.predator.compatibility.avp_alien.PredatorParasiteAttachmentOffsetData;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

import java.util.List;

public class PredatorClient {

    public static final BLibClientMod MOD = BLibClientMod.createFor(Predator.MOD);

    /** Yautja blood in the bottle, #20FF20. Fully opaque (1.21 item tints are ARGB). */
    public static final int YAUTJA_BLOOD_COLOR = 0xFF20FF20;

    /**
     * Client-setup tasks a loader module needs run. BLib rejects event registration outside the mod's initialization
     * window, which a loader module's constructor has already left, so {@link #initialize()} registers one callback
     * that runs these. Add to it before setup runs.
     */
    public static final java.util.List<Runnable> LOADER_CLIENT_SETUP = new java.util.ArrayList<>();

    public static void initialize() {
        // Drops on BLib's shared JEI, REI and EMI tabs.
        com.predator.client.compat.PredatorViewers.register();

        MOD.initialize(PredatorClient::runInitialization);
    }

    private static void runInitialization() {
        // The worn gauntlet's right-click arms the shoulder caster's trigger (ShoulderCaster.clientUse).
        com.predator.common.gameplay.item.gauntlet.ShoulderCaster.clientUse =
            player -> com.predator.client.shouldercaster.ShoulderCasterClient.onUse(player);

        registerArmorRenderers();
        registerBlockEntityRenderers();
        registerEntityRenderers();

        // The predator (clans) page of BLib's faction hub.
        PredatorFactionHub.register(MOD);

        // ReMorphed / Walkers: animate a player morphed into a yautja. Does nothing without Walkers.
        com.predator.compatibility.walkers.client.WalkersShapeAnimations.register();

        // Vanilla's potion model with its liquid layer (layer 0) tinted #20FF20, distinct from Metamorphosis's #8BF200.
        // The bottle layer (1) is left as it is.
        MOD.registries()
            .registerItemColor(
                (itemStack, layer) -> layer == 0 ? YAUTJA_BLOOD_COLOR : -1,
                java.util.List.of(com.predator.common.registry.init.item.PredatorItems.YAUTJA_BLOOD_BOTTLE)
            );

        // Yautja blood is a flat cut-out decal; the gaps between the drops must be see-through.
        MOD.registries()
            .registerBlockRenderLayer(
                com.predator.common.registry.init.PredatorBlocks.YAUTJA_BLOOD,
                net.minecraft.client.renderer.RenderType.cutout()
            );

        // Two decor pieces have faces that sample see-through pixels of their texture (the banner's tassel tip, the
        // spine's underside); drawn solid those pixels showed as dark specks.
        MOD.registries()
            .registerBlockRenderLayer(
                com.predator.common.gameplay.wright.WrightBlocks.HONOUR_BANNER,
                net.minecraft.client.renderer.RenderType.cutout()
            );
        MOD.registries()
            .registerBlockRenderLayer(
                com.predator.common.gameplay.wright.WrightBlocks.SPINE_TROPHY,
                net.minecraft.client.renderer.RenderType.cutout()
            );

        // Stone pieces draw cut-out: campfire flames, bead strands and sun discs have see-through pixels. (NeoForge
        // also
        // reads render_type from the models; Fabric needs this.)
        com.predator.common.gameplay.wright.piece.StonePieces.ALL.forEach(
            block -> MOD.registries().registerBlockRenderLayer(block, net.minecraft.client.renderer.RenderType.cutout())
        );
        // Water pieces use vanilla's semi-transparent water texture, so they are translucent (registered after the
        // cut-out line above to replace it). Items tint it water blue; the block colour is registered per loader.
        for (var id : com.predator.client.render.block.WaterPieceColors.IDS) {
            MOD.registries()
                .registerBlockRenderLayer(
                    () -> com.predator.common.gameplay.wright.piece.StonePieces.byId(id),
                    net.minecraft.client.renderer.RenderType.translucent()
                );
        }
        // The crystal skull is clear crystal: translucent, after the cut-out line above so it replaces it.
        MOD.registries()
            .registerBlockRenderLayer(
                () -> com.predator.common.gameplay.wright.piece.StonePieces.byId("crystal_skull"),
                net.minecraft.client.renderer.RenderType.translucent()
            );
        MOD.registries()
            .registerItemColor(
                (itemStack, layer) -> layer == 0 ? com.predator.client.render.block.WaterPieceColors.DEFAULT_WATER : -1,
                com.predator.client.render.block.WaterPieceColors.IDS
                    .stream().<java.util.function.Supplier<? extends net.minecraft.world.item.Item>>map(
                        id -> () -> com.predator.common.gameplay.wright.piece.StonePieces.byId(id).asItem()
                    )
                    .toList()
            );
        registerItemRenderers();

        // Menu screens are bound in the loader client entrypoints: registerMenuScreen names a type that is
        // package-private in the vanilla :common compiles against.
        PredatorVisionPostEffects.register(MOD);
        PredatorKeybindingRegistry.initialize();

        // Lets common code ask "is this cloaked?" without importing a client class, which would break runDatagen.
        PredatorCloakClientState.install();
        // The Hunter's Journal screen, reached from the common item through this hook.
        com.predator.common.gameplay.journal.HuntersJournal.installOpener(
            () -> net.minecraft.client.Minecraft.getInstance()
                .setScreen(new com.predator.client.screen.journal.HuntersJournalScreen())
        );
        PredatorMudClientState.install();
        PredatorClientPacketHandlerRegistry.initialize();

        // Runs the LOADER_CLIENT_SETUP tasks inside BLib's initialization window.
        MOD.events().onClientSetup().register(() -> LOADER_CLIENT_SETUP.forEach(Runnable::run));

        MOD.events()
            .onClientSetup()
            .register(
                // Items with their own animator need an AZ_ID, or the animator is rebuilt every frame and no clip
                // plays.
                // Registration is opt-in and nothing warns when it is missing. PredatorItems.initialize also registers
                // these
                // on both sides (a dedicated server assigns the id); this is a harmless repeat.
                () -> AzIdentityRegistry.register(
                    PredatorItems.GAUNTLET.get(),
                    PredatorItems.COMBI_STICK.get(),
                    PredatorItems.HAND_CASTER.get(),
                    PredatorItems.WOLF_HAND_CASTER.get(),
                    PredatorItems.BATTLEAXE.get()
                )
            );

        if (AVPAlien.MOD.isLoaded()) {
            MOD.events().onClientSetup().register(() -> {
                registerEntityHeadData();
                registerParasiteHeadAttachmentOffsetData();
            });
        }
    }

    private static void registerArmorRenderers() {
        MOD.registries()
            .registerArmorRenderer(
                JunglePredatorArmorRenderer::new,
                List.of(
                    PredatorArmorItems.JUNGLE_PREDATOR_HELMET,
                    PredatorArmorItems.JUNGLE_PREDATOR_CHESTPLATE,
                    PredatorArmorItems.JUNGLE_PREDATOR_LEGGINGS,
                    PredatorArmorItems.JUNGLE_PREDATOR_BOOTS
                )
            );
    }

    private static void registerBlockEntityRenderers() {
        MOD.registries()
            .registerBlockEntityRenderer(
                PredatorBlockEntityTypes.TRIP_MINE,
                (BlockEntityRendererProvider.Context rendererDispatcherIn) -> new TripMineRenderer()
            );
        MOD.registries()
            .registerBlockEntityRenderer(
                PredatorBlockEntityTypes.GAUNTLET,
                (BlockEntityRendererProvider.Context rendererDispatcherIn) -> new GauntletBlockRenderer()
            );
        MOD.registries()
            .registerBlockEntityRenderer(
                PredatorBlockEntityTypes.SKINNED_CORPSE,
                (BlockEntityRendererProvider.Context rendererDispatcherIn) -> new com.predator.client.render.block.SkinnedCorpseRenderer()
            );
        // The items on the Honour set's holders and relics.
        MOD.registries()
            .registerBlockEntityRenderer(
                PredatorBlockEntityTypes.DISPLAY,
                (BlockEntityRendererProvider.Context rendererDispatcherIn) -> new com.predator.client.render.block.DisplayRenderer()
            );
        // The shelves: an item where one was put, else that spot's default group.
        MOD.registries()
            .registerBlockEntityRenderer(
                PredatorBlockEntityTypes.WRIGHT_SHELF,
                (BlockEntityRendererProvider.Context rendererDispatcherIn) -> new com.predator.client.render.block.WrightShelfRenderer()
            );
        // Food roasting on the hearths.
        MOD.registries()
            .registerBlockEntityRenderer(
                PredatorBlockEntityTypes.HEARTH,
                (BlockEntityRendererProvider.Context rendererDispatcherIn) -> new com.predator.client.render.block.HearthRenderer()
            );
        // The skull resting on an Offering Altar.
        MOD.registries()
            .registerBlockEntityRenderer(
                PredatorBlockEntityTypes.OFFERING_ALTAR,
                (BlockEntityRendererProvider.Context rendererDispatcherIn) -> new com.predator.client.render.block.OfferingAltarRenderer()
            );
        // The Mason's statues, drawn from their origin part.
        MOD.registries()
            .registerBlockEntityRenderer(
                PredatorBlockEntityTypes.STATUE,
                (BlockEntityRendererProvider.Context rendererDispatcherIn) -> new com.predator.client.render.block.StatueRenderer()
            );
        // The sarcophagus's sliding lid (the other storage pieces share the block entity and draw nothing).
        MOD.registries()
            .registerBlockEntityRenderer(
                PredatorBlockEntityTypes.WRIGHT_STORAGE,
                (BlockEntityRendererProvider.Context rendererDispatcherIn) -> new com.predator.client.render.block.SarcophagusLidRenderer()
            );
        // The ovomorph pedestal: its lid and lift, and the egg inside.
        MOD.registries()
            .registerBlockEntityRenderer(
                PredatorBlockEntityTypes.OVOMORPH_PEDESTAL,
                (
                    BlockEntityRendererProvider.Context rendererDispatcherIn
                ) -> new com.predator.client.render.block.OvomorphPedestalRenderer()
            );
        // Placed xeno skulls, and the skull mounted on a stand.
        MOD.registries()
            .registerBlockEntityRenderer(
                PredatorBlockEntityTypes.XENO_SKULL,
                (BlockEntityRendererProvider.Context rendererDispatcherIn) -> new com.predator.client.render.block.XenoSkullRenderer()
            );
        MOD.registries()
            .registerBlockEntityRenderer(
                PredatorBlockEntityTypes.TROPHY_STAND,
                (BlockEntityRendererProvider.Context rendererDispatcherIn) -> new com.predator.client.render.block.TrophyStandRenderer()
            );
    }

    private static void registerEntityHeadData() {
        EntityHeadDataCache.put(PredatorEntityTypes.YAUTJA, PredatorEntityHeadData.YAUTJA);
    }

    /** Size of a thrown or stuck grenade, as a share of an ordinary item. World model only, not the held item. */
    private static final float GRENADE_RENDER_SCALE = 0.5F;

    @SuppressWarnings({ "unchecked", "rawtypes" })
    private static net.minecraft.client.renderer.entity.EntityRendererProvider<com.predator.common.gameplay.entity.projectile.SpearProjectile> spearRenderer(
        com.predator.common.gameplay.item.combistick.SpearItem.Kind kind
    ) {
        return (net.minecraft.client.renderer.entity.EntityRendererProvider) context -> new com.predator.client.render.entity.SpearRenderer(
            context,
            kind
        );
    }

    /** Shields still waiting for their {@code blocking} property (their item was not registered yet). */
    private static final java.util.List<com.blib.api.common.registry.v1.BLibHolder<? extends net.minecraft.world.item.Item>> PENDING_BLOCKING_SHIELDS =
        new java.util.ArrayList<>();

    /**
     * Gives each queued shield vanilla's {@code blocking} property once its item is registered: 1 while that exact
     * stack is being used, which switches the item model to its {@code _blocking} model through the model's overrides.
     * Tried at the end of client init and again on world join; both on the render thread.
     */
    public static void registerShieldBlockingProperties() {
        registerDyeProperties();
        registerToolProperties();

        if (PENDING_BLOCKING_SHIELDS.isEmpty()) {
            return;
        }
        var iterator = PENDING_BLOCKING_SHIELDS.iterator();
        while (iterator.hasNext()) {
            var holder = iterator.next();
            if (holder.isBound()) {
                com.predator.mixin.ItemPropertiesInvoker_Blocking.avp_predator$register(
                    holder.get(),
                    net.minecraft.resources.ResourceLocation.withDefaultNamespace("blocking"),
                    (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F
                );
                iterator.remove();
            }
        }
    }

    private static boolean toolPropertiesRegistered;

    /**
     * The bows' pull stages and the whip's extended sprite. Registered here, through the invoker, so both loaders get
     * them; runs with the shield properties once the items are bound.
     */
    private static void registerToolProperties() {
        if (toolPropertiesRegistered) {
            return;
        }
        var whip = com.predator.common.registry.init.item.PredatorItems.WHIP;
        var veritaniumBow = com.predator.common.registry.init.item.PredatorItems.VERITANIUM_BOW;
        var plasmaBow = com.predator.common.registry.init.item.PredatorItems.PLASMA_BOW;
        if (!whip.isBound() || !veritaniumBow.isBound() || !plasmaBow.isBound()) {
            return;
        }
        toolPropertiesRegistered = true;

        for (var bow : new net.minecraft.world.item.Item[] { veritaniumBow.get(), plasmaBow.get() }) {
            com.predator.mixin.ItemPropertiesInvoker_Blocking.avp_predator$register(
                bow,
                net.minecraft.resources.ResourceLocation.withDefaultNamespace("pull"),
                (stack, level, holder, seed) -> {
                    if (holder == null || holder.getUseItem() != stack) {
                        return 0.0F;
                    }

                    return (stack.getUseDuration(holder) - holder.getUseItemRemainingTicks()) / 20.0F;
                }
            );
            com.predator.mixin.ItemPropertiesInvoker_Blocking.avp_predator$register(
                bow,
                net.minecraft.resources.ResourceLocation.withDefaultNamespace("pulling"),
                (stack, level, holder, seed) -> holder != null && holder.isUsingItem() && holder.getUseItem() == stack ? 1.0F : 0.0F
            );
        }

        com.predator.mixin.ItemPropertiesInvoker_Blocking.avp_predator$register(
            whip.get(),
            com.predator.PredatorResources.location("extended"),
            (stack, level, holder, seed) -> holder != null && com.predator.common.gameplay.whip.WhipItem.isExtended(stack, holder)
                ? 1.0F
                : 0.0F
        );
    }

    private static boolean dyePropertiesRegistered;

    /**
     * The dyeable furniture items show their colour: {@code avp_predator:dye} is the colour's index / 16 (0 when
     * natural), which the item model's overrides turn into that colour's model. Runs with the shield properties.
     */
    private static void registerDyeProperties() {
        if (dyePropertiesRegistered) {
            return;
        }

        for (var holder : com.predator.common.gameplay.wright.piece.StonePieces.ALL) {
            if (!holder.isBound()) {
                return;
            }
        }

        dyePropertiesRegistered = true;
        var id = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(com.predator.Predator.MOD_ID, "dye");

        for (var holder : com.predator.common.gameplay.wright.piece.StonePieces.ALL) {
            if (holder.get() instanceof com.predator.common.gameplay.wright.piece.DyeablePieceBlock piece) {
                com.predator.mixin.ItemPropertiesInvoker_Blocking.avp_predator$register(
                    piece.asItem(),
                    id,
                    (stack, level, entity, seed) -> com.predator.common.gameplay.wright.piece.DyeablePieces.colorOf(stack).ordinal() / 16.0F
                );
            }
        }
    }

    private static void registerEntityRenderers() {
        MOD.registries().registerEntityRenderer(PredatorEntityTypes.PLASMA_BOLT, PlasmaBoltRenderer::new);
        // The Wright seat is invisible.
        MOD.registries().registerEntityRenderer(PredatorEntityTypes.WRIGHT_SEAT, net.minecraft.client.renderer.entity.NoopRenderer::new);
        MOD.registries().registerEntityRenderer(PredatorEntityTypes.VERITANIUM_DART, VeritaniumDartRenderer::new);
        MOD.registries().registerEntityRenderer(PredatorEntityTypes.FIRE_PELLET, FirePelletRenderer::new);
        // Thrown grenades draw at GRENADE_RENDER_SCALE; the one-argument renderer form is 1.0.
        MOD.registries()
            .registerEntityRenderer(
                PredatorEntityTypes.YAUTJA_GRENADE,
                context -> new net.minecraft.client.renderer.entity.ThrownItemRenderer<>(context, GRENADE_RENDER_SCALE, false)
            );
        MOD.registries().registerEntityRenderer(PredatorEntityTypes.PLASMA_CLOUD, PlasmaCloudRenderer::new);
        MOD.registries().registerEntityRenderer(PredatorEntityTypes.PLASMA_BOLT_ARROW, PlasmaBoltArrowRenderer::new);
        MOD.registries().registerEntityRenderer(PredatorEntityTypes.WHIP_LASH, WhipLashRenderer::new);
        MOD.registries().registerEntityRenderer(PredatorEntityTypes.WHIP_HOOK, WhipHookRenderer::new);

        // The ordinary shuriken flies upright, spinning like a wheel; everything else here keeps the flat spin.
        MOD.registries().registerEntityRenderer(PredatorEntityTypes.SHURIKEN, SpinningItemRenderer::vertical);
        MOD.registries().registerEntityRenderer(PredatorEntityTypes.SMART_DISC, SpinningItemRenderer::new);
        // The plasma shuriken spins flat, like the smart disc.
        MOD.registries().registerEntityRenderer(PredatorEntityTypes.PLASMA_SHURIKEN, SpinningItemRenderer::new);
        MOD.registries()
            .registerEntityRenderer(
                PredatorEntityTypes.VERITANIUM_ARROW,
                com.predator.client.render.entity.VeritaniumArrowRenderer::new
            );
        // The net reuses the spinning item renderer: it is just an object tumbling through the air.
        MOD.registries().registerEntityRenderer(PredatorEntityTypes.NET, SpinningItemRenderer::new);
        MOD.registries().registerEntityRenderer(PredatorEntityTypes.COMBI_STICK, CombiStickRenderer::new);
        // The worshippers (both types draw the same way; the job decides the outfit).
        MOD.registries()
            .registerEntityRenderer(PredatorEntityTypes.WORSHIPPER, com.predator.client.render.entity.worshipper.WorshipperRenderer::new);
        MOD.registries()
            .registerEntityRenderer(
                PredatorEntityTypes.WORSHIPPER_WARRIOR,
                com.predator.client.render.entity.worshipper.WorshipperRenderer::new
            );
        // The thrown worshipper spears. The cast only widens the generic: SpearRenderer draws a CombiStickProjectile,
        // and every SpearProjectile is one.
        MOD.registries()
            .registerEntityRenderer(
                PredatorEntityTypes.VERITANIUM_SPEAR,
                spearRenderer(com.predator.common.gameplay.item.combistick.SpearItem.Kind.VERITANIUM)
            );
        MOD.registries()
            .registerEntityRenderer(
                PredatorEntityTypes.XENO_SPEAR,
                spearRenderer(com.predator.common.gameplay.item.combistick.SpearItem.Kind.XENO)
            );
        MOD.registries().registerEntityRenderer(PredatorEntityTypes.YAUTJA, YautjaRenderer::new);
    }

    private static void registerParasiteHeadAttachmentOffsetData() {
        ParasiteHeadAttachmentOffsetDataCache.put(PredatorEntityTypes.YAUTJA, PredatorParasiteAttachmentOffsetData.YAUTJA);
    }

    private static void registerItemRenderers() {
        MOD.registries().registerItemRenderer(PredatorBlockItems.TRIP_MINE_BLOCK, name -> TripMineItemRenderer::new);
        // Every Mason statue item shows its statue.
        PredatorBlockItems.STATUE_ITEMS.forEach(
            item -> MOD.registries().registerItemRenderer(item, name -> com.predator.client.render.item.StatueItemRenderer::new)
        );
        // The ovomorph pedestal shows its model too.
        MOD.registries()
            .registerItemRenderer(
                PredatorBlockItems.OVOMORPH_PEDESTAL,
                name -> com.predator.client.render.item.OvomorphPedestalItemRenderer::new
            );
        // Skin displays draw their skin in the inventory and hand too, not just the empty frame.
        for (var skin : com.predator.common.gameplay.wright.display.Skin.values()) {
            var holder = com.predator.common.gameplay.wright.display.DisplayBlocks.skin(skin);
            MOD.registries()
                .registerItemRenderer(() -> holder.get().asItem(), name -> com.predator.client.render.item.SkinDisplayItemRenderer::new);
        }
        MOD.registries().registerItemRenderer(PredatorItems.COMBI_STICK, name -> CombiStickItemRenderer::new);
        // The worshipper spears in hand.
        MOD.registries()
            .registerItemRenderer(
                PredatorItems.VERITANIUM_SPEAR,
                name -> () -> new com.predator.client.render.item.SpearItemRenderer(
                    com.predator.common.gameplay.item.combistick.SpearItem.Kind.VERITANIUM
                )
            );
        MOD.registries()
            .registerItemRenderer(
                PredatorItems.XENO_SPEAR,
                name -> () -> new com.predator.client.render.item.SpearItemRenderer(
                    com.predator.common.gameplay.item.combistick.SpearItem.Kind.XENO
                )
            );
        // The worshipper shields, with vanilla's held/blocking model switch.
        MOD.registries()
            .registerItemRenderer(
                PredatorItems.WORSHIPPER_SHIELD,
                name -> () -> new com.predator.client.render.item.WorshipperShieldItemRenderer("worshipper_shield")
            );
        MOD.registries()
            .registerItemRenderer(
                PredatorItems.WAR_PAINTED_DRONE_SHIELD,
                name -> () -> new com.predator.client.render.item.WorshipperShieldItemRenderer("war_painted_drone_shield")
            );
        PENDING_BLOCKING_SHIELDS.add(PredatorItems.WORSHIPPER_SHIELD);
        PENDING_BLOCKING_SHIELDS.add(PredatorItems.WAR_PAINTED_DRONE_SHIELD);
        // Fabric: the items exist already. NeoForge: not yet - joining a world does it
        // (MixinClientLevel_ShieldBlockingProperty).
        registerShieldBlockingProperties();
        MOD.registries().registerItemRenderer(PredatorItems.BATTLEAXE, name -> BattleaxeItemRenderer::new);
        MOD.registries()
            .registerItemRenderer(PredatorItems.HAND_CASTER, name -> com.predator.client.render.item.HandCasterItemRenderer::new);
        // The Wolf's caster is the same model and clips.
        MOD.registries()
            .registerItemRenderer(PredatorItems.WOLF_HAND_CASTER, name -> com.predator.client.render.item.HandCasterItemRenderer::new);
        MOD.registries().registerItemRenderer(PredatorItems.GAUNTLET, name -> GauntletItemRenderer::new);

        // The xeno skull items, one renderer each (the model and texture follow the item's caste).
        PredatorBlockItems.XENO_SKULL_ITEMS.values()
            .forEach(
                item -> MOD.registries().registerItemRenderer(item, name -> com.predator.client.render.item.XenoSkullItemRenderer::new)
            );
    }
}
