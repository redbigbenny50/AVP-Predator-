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

    /** Yautja blood in the bottle, #20FF20 — [stated] "go with bright". Fully opaque (1.21 item tints are ARGB). */
    public static final int YAUTJA_BLOOD_COLOR = 0xFF20FF20;

    /**
     * Client-setup work a LOADER module needs to run.
     * <p>
     * ⚠⚠ TWO CONSTRAINTS MEET HERE. Some client calls — {@code ItemProperties.register} for the whip's "extended"
     * sprite — are private in vanilla and only callable from the NeoForge module, where the access transformer opens
     * them. But BLib refuses event registration outside the mod's initialization window
     * ({@code BLibModInitializationException: Attempted to register an event outside of mod's initialization window}),
     * and a loader module's constructor is already past it by the time {@link #initialize()} returns.
     * <p>
     * So the loader module ADDS a task here and {@link #initialize()} — which runs inside the window — registers the
     * one callback that drains them. Add to this before or after calling initialize(); it is read at setup.
     */
    public static final java.util.List<Runnable> LOADER_CLIENT_SETUP = new java.util.ArrayList<>();

    public static void initialize() {
        // Oct 24 - drops on BLib's shared JEI, REI and EMI tabs.
        com.predator.client.compat.PredatorViewers.register();

        MOD.initialize(PredatorClient::runInitialization);
    }

    private static void runInitialization() {
        // Nov 18 - the worn gauntlet's right-click arms the shoulder caster's trigger (ShoulderCaster.clientUse).
        com.predator.common.gameplay.item.gauntlet.ShoulderCaster.clientUse =
            player -> com.predator.client.shouldercaster.ShoulderCasterClient.onUse(player);

        registerArmorRenderers();
        registerBlockEntityRenderers();
        registerEntityRenderers();

        // Nov 29 - the predator (clans) page of BLib's faction hub.
        PredatorFactionHub.register(MOD);

        // ReMorphed / Walkers: animate a player morphed into a yautja. Does nothing without Walkers.
        com.predator.compatibility.walkers.client.WalkersShapeAnimations.register();

        // [stated] "use the normal potion texture with the hex code of the predator blood color": vanilla's potion
        // model, its liquid layer (layer 0) tinted bright green, #20FF20, chosen against Metamorphosis's #8BF200 so
        // the two read apart. The bottle layer (1) is left as it is.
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

        // Nov 8 - the stone pieces draw cut-out: campfire flames, bead strands and the sun discs have see-through
        // pixels. (NeoForge also reads render_type from the models; Fabric needs this.)
        com.predator.common.gameplay.wright.piece.StonePieces.ALL.forEach(
            block -> MOD.registries().registerBlockRenderLayer(block, net.minecraft.client.renderer.RenderType.cutout())
        );
        // Nov 9 - the water pieces' water is vanilla's water texture, which is semi-transparent: translucent, after the
        // cut-out line above so it replaces it for them. Their items tint the grey water texture vanilla's water blue;
        // the block colour (biome water) is registered per loader, BLib having no block-colour hook.
        for (var id : com.predator.client.render.block.WaterPieceColors.IDS) {
            MOD.registries()
                .registerBlockRenderLayer(
                    () -> com.predator.common.gameplay.wright.piece.StonePieces.byId(id),
                    net.minecraft.client.renderer.RenderType.translucent()
                );
        }
        // Nov 14 - the crystal skull is clear crystal: translucent, after the cut-out line above so it replaces it.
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

        // ⚠ BLib owns the menu-screen binding on both loaders, so this is the one place it can be done without a
        // loader-specific hook.
        // ⚠⚠ MOVED TO THE LOADER CLIENT ENTRYPOINTS. registerMenuScreen names MenuScreens.ScreenConstructor in
        // its signature, and that type is package-private in the unpatched vanilla the :common module compiles
        // against — an access widener declared in this mod does not reach common. Both loader client classes
        // call it instead, where the access exists.
        PredatorVisionPostEffects.register(MOD);
        PredatorKeybindingRegistry.initialize();

        // Installs the client-side cloak lookup into the common facade, so common code can ask "is this cloaked?"
        // without importing a client class — the reference that would silently kill runDatagen.
        PredatorCloakClientState.install();
        // Nov 30 - the Hunter's Journal screen, reached from the common item through this hook.
        com.predator.common.gameplay.journal.HuntersJournal.installOpener(
            () -> net.minecraft.client.Minecraft.getInstance()
                .setScreen(new com.predator.client.screen.journal.HuntersJournalScreen())
        );
        PredatorMudClientState.install();
        PredatorClientPacketHandlerRegistry.initialize();

        // ⚠⚠ INSIDE onClientSetup, NOT beside it. runInitialization runs during FMLConstructModEvent, where
        // BLibHolder.get() throws "Trying to access unbound value" — registerAll() QUEUES registration, it does
        // not bind the holders. The setup callback fires once the registries are populated.
        //
        // ⚠⚠ AND THIS CALL IS WHY THE GAUNTLET ARM RENDERS AT ALL. Traced through BLib:
        // ItemStackMixin_AzItemStackIdentityRegistry sets the AZ_ID component ONLY when hasIdentity(item)
        // AzIdentifiableItemStackAnimatorCache stores and looks up an animator BY that AZ_ID
        // Without it no stack gets an AZ_ID, the cache never hits, and AzProvider builds a NEW ANIMATOR EVERY
        // FRAME — measured as a different animator id per frame with playing=false forever. BLib only swaps an
        // arm bone for the player skin while a track IS playing.
        //
        // ⚠ Registration is OPT-IN and nothing warns when it is missing. Any future item with its own animator
        // must be added here.
        // 🚨 Nov 22 - client-only was WRONG. Since BLib's Oct 29 change the SERVER gives an equipped item its id, so
        // on a dedicated server none of these animated. The registration that matters is now PredatorItems.initialize
        // (common setup, both sides); this one is left as a harmless repeat.
        // Whatever the loader module handed us (see LOADER_CLIENT_SETUP), run inside the window BLib requires.
        MOD.events().onClientSetup().register(() -> LOADER_CLIENT_SETUP.forEach(Runnable::run));

        MOD.events()
            .onClientSetup()
            .register(
                // ⚠ HAND_CASTER: without an AZ_ID its animator is rebuilt every frame and no clip can establish itself
                // (the combi stick's lesson) — its idle and fire clips would never have played. BATTLEAXE: the
                // main-hand
                // equip fix recognises "the same axe" by its AZ_ID.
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
        // Nov 7 - the items on the Honour set's holders and relics.
        MOD.registries()
            .registerBlockEntityRenderer(
                PredatorBlockEntityTypes.DISPLAY,
                (BlockEntityRendererProvider.Context rendererDispatcherIn) -> new com.predator.client.render.block.DisplayRenderer()
            );
        // Nov 8 - the shelves: an item where one was put, else that spot's default group.
        MOD.registries()
            .registerBlockEntityRenderer(
                PredatorBlockEntityTypes.WRIGHT_SHELF,
                (BlockEntityRendererProvider.Context rendererDispatcherIn) -> new com.predator.client.render.block.WrightShelfRenderer()
            );
        // Nov 8 - food roasting on the hearths.
        MOD.registries()
            .registerBlockEntityRenderer(
                PredatorBlockEntityTypes.HEARTH,
                (BlockEntityRendererProvider.Context rendererDispatcherIn) -> new com.predator.client.render.block.HearthRenderer()
            );
        // Nov 29 - the skull resting on an Offering Altar.
        MOD.registries()
            .registerBlockEntityRenderer(
                PredatorBlockEntityTypes.OFFERING_ALTAR,
                (BlockEntityRendererProvider.Context rendererDispatcherIn) -> new com.predator.client.render.block.OfferingAltarRenderer()
            );
        // Nov 8 - the Mason's statues, drawn from their origin part.
        MOD.registries()
            .registerBlockEntityRenderer(
                PredatorBlockEntityTypes.STATUE,
                (BlockEntityRendererProvider.Context rendererDispatcherIn) -> new com.predator.client.render.block.StatueRenderer()
            );
        // Nov 10 - the sarcophagus's sliding lid (the other storage pieces share the block entity and draw nothing).
        MOD.registries()
            .registerBlockEntityRenderer(
                PredatorBlockEntityTypes.WRIGHT_STORAGE,
                (BlockEntityRendererProvider.Context rendererDispatcherIn) -> new com.predator.client.render.block.SarcophagusLidRenderer()
            );
        // Nov 10 - the ovomorph pedestal: its lid and lift, and the egg inside.
        MOD.registries()
            .registerBlockEntityRenderer(
                PredatorBlockEntityTypes.OVOMORPH_PEDESTAL,
                (
                    BlockEntityRendererProvider.Context rendererDispatcherIn
                ) -> new com.predator.client.render.block.OvomorphPedestalRenderer()
            );
        // Nov 7 - placed xeno skulls, and the skull mounted on a stand.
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

    /**
     * Size of a thrown or stuck grenade, as a share of an ordinary item. ⚠ Changes the world model only, not the held
     * item.
     */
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

    /** Nov 8 - shields still waiting for their {@code blocking} property (their item was not registered yet). */
    private static final java.util.List<com.blib.api.common.registry.v1.BLibHolder<? extends net.minecraft.world.item.Item>> PENDING_BLOCKING_SHIELDS =
        new java.util.ArrayList<>();

    /**
     * Gives each queued shield vanilla's {@code blocking} property once its item is registered: 1 while that exact
     * stack is being used, which switches the item model to its {@code _blocking} model through the model's overrides.
     * Tried at the end of client init and again on world join; both on the render thread.
     */
    public static void registerShieldBlockingProperties() {
        registerDyeProperties();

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

    private static boolean dyePropertiesRegistered;

    /**
     * Nov 8 - the dyeable furniture items show their colour: {@code avp_predator:dye} is the colour's index / 16 (0
     * when natural), which the item model's overrides turn into that colour's model. Runs with the shield properties -
     * at client init and again on world join - and only once every piece's item exists.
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
        // Nov 8 - the Wright seat is invisible.
        MOD.registries().registerEntityRenderer(PredatorEntityTypes.WRIGHT_SEAT, net.minecraft.client.renderer.entity.NoopRenderer::new);
        MOD.registries().registerEntityRenderer(PredatorEntityTypes.VERITANIUM_DART, VeritaniumDartRenderer::new);
        MOD.registries().registerEntityRenderer(PredatorEntityTypes.FIRE_PELLET, FirePelletRenderer::new);
        // [stated] the thrown grenade drew far too big at full item size — "about 60% ... maybe even 50%". Vanilla's
        // thrown-item renderer takes a scale; the one-argument form is 1.0.
        MOD.registries()
            .registerEntityRenderer(
                PredatorEntityTypes.YAUTJA_GRENADE,
                context -> new net.minecraft.client.renderer.entity.ThrownItemRenderer<>(context, GRENADE_RENDER_SCALE, false)
            );
        MOD.registries().registerEntityRenderer(PredatorEntityTypes.PLASMA_CLOUD, PlasmaCloudRenderer::new);
        MOD.registries().registerEntityRenderer(PredatorEntityTypes.PLASMA_BOLT_ARROW, PlasmaBoltArrowRenderer::new);
        MOD.registries().registerEntityRenderer(PredatorEntityTypes.WHIP_LASH, WhipLashRenderer::new);
        MOD.registries().registerEntityRenderer(PredatorEntityTypes.WHIP_HOOK, WhipHookRenderer::new);

        // ⚠ The "cord is out" predicate the whip's item model switches on — the same trick Chain of Souls uses to
        // swap to an empty-handle sprite. Registered in client setup so the model has it before any model is baked.

        // ⚠⚠ NO "extended" MODEL PREDICATE HERE, DELIBERATELY. ItemProperties.register is PRIVATE in vanilla — both
        // overloads — and only looks callable through NeoForge's access transformer, so it compiles in a NeoForge
        // harness and fails in :common. Registering it needs loader-specific code (NeoForge can call ItemProperties
        // directly; Fabric needs its own model-predicate registry), which is a separate change. Until then the whip
        // always shows its coiled sprite and textures/item/whip_extended.png is simply unused — WhipItem.isExtended
        // is still there and still correct, so wiring it up later is one call per loader.
        // ⚠ VERTICAL. [stated] Sep 25: the ordinary shuriken flies upright, spinning like a wheel; the PLASMA one
        // stays flat. Everything else on this list keeps the flat frisbee spin.
        MOD.registries().registerEntityRenderer(PredatorEntityTypes.SHURIKEN, SpinningItemRenderer::vertical);
        MOD.registries().registerEntityRenderer(PredatorEntityTypes.SMART_DISC, SpinningItemRenderer::new);
        // [stated] "the plasma shuriken is horizonal like the smart disc" — the same flat renderer.
        MOD.registries().registerEntityRenderer(PredatorEntityTypes.PLASMA_SHURIKEN, SpinningItemRenderer::new);
        MOD.registries()
            .registerEntityRenderer(
                PredatorEntityTypes.VERITANIUM_ARROW,
                com.predator.client.render.entity.VeritaniumArrowRenderer::new
            );
        // ⚠ The NET and the thrown COMBI_STICK reuse the spinning item renderer — both are objects tumbling through
        // the air, and neither needs its own model in flight.
        MOD.registries().registerEntityRenderer(PredatorEntityTypes.NET, SpinningItemRenderer::new);
        MOD.registries().registerEntityRenderer(PredatorEntityTypes.COMBI_STICK, CombiStickRenderer::new);
        // Nov 8 - the worshippers (both types draw the same way; the job decides the outfit).
        MOD.registries()
            .registerEntityRenderer(PredatorEntityTypes.WORSHIPPER, com.predator.client.render.entity.worshipper.WorshipperRenderer::new);
        MOD.registries()
            .registerEntityRenderer(
                PredatorEntityTypes.WORSHIPPER_WARRIOR,
                com.predator.client.render.entity.worshipper.WorshipperRenderer::new
            );
        // Nov 8 - the thrown worshipper spears. ⚠ The cast only widens the generic: SpearRenderer draws a
        // CombiStickProjectile, and every SpearProjectile is one.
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
        // Nov 8 - every Mason statue item shows its statue.
        PredatorBlockItems.STATUE_ITEMS.forEach(
            item -> MOD.registries().registerItemRenderer(item, name -> com.predator.client.render.item.StatueItemRenderer::new)
        );
        // Nov 10 - the ovomorph pedestal shows its model too.
        MOD.registries()
            .registerItemRenderer(
                PredatorBlockItems.OVOMORPH_PEDESTAL,
                name -> com.predator.client.render.item.OvomorphPedestalItemRenderer::new
            );
        // Nov 8 - skin displays draw their skin in the inventory and hand too, not just the empty frame.
        for (var skin : com.predator.common.gameplay.wright.display.Skin.values()) {
            var holder = com.predator.common.gameplay.wright.display.DisplayBlocks.skin(skin);
            MOD.registries()
                .registerItemRenderer(() -> holder.get().asItem(), name -> com.predator.client.render.item.SkinDisplayItemRenderer::new);
        }
        MOD.registries().registerItemRenderer(PredatorItems.COMBI_STICK, name -> CombiStickItemRenderer::new);
        // Nov 8 - the worshipper spears in hand.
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
        // Nov 8 - the worshipper shields, with vanilla's held/blocking model switch.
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
        // Nov 24 - the Wolf's caster is the same model and clips.
        MOD.registries()
            .registerItemRenderer(PredatorItems.WOLF_HAND_CASTER, name -> com.predator.client.render.item.HandCasterItemRenderer::new);
        MOD.registries().registerItemRenderer(PredatorItems.GAUNTLET, name -> GauntletItemRenderer::new);

        // Nov 7 - the xeno skull items, one renderer each (the model and texture follow the item's caste).
        PredatorBlockItems.XENO_SKULL_ITEMS.values()
            .forEach(
                item -> MOD.registries().registerItemRenderer(item, name -> com.predator.client.render.item.XenoSkullItemRenderer::new)
            );
    }
}
