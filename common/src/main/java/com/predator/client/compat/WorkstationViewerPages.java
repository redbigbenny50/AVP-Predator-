package com.predator.client.compat;

import com.blib.api.client.viewer.v1.BLibViewers;
import com.blib.api.client.viewer.v1.ViewerCategory;
import com.blib.api.client.viewer.v1.ViewerPage;
import com.blib.api.client.viewer.v1.ViewerSlot;
import com.predator.Predator;
import com.predator.common.gameplay.workstation.ButcherMenu;
import com.predator.common.gameplay.workstation.feast.FeastMeat;
import com.predator.common.gameplay.workstation.sharpen.Sharpening;
import com.predator.common.gameplay.wright.WrightBlocks;
import com.predator.common.gameplay.wright.piece.StonePieces;
import com.predator.common.registry.init.PredatorDataComponents;
import com.predator.common.registry.init.item.PredatorBlockItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * The Metalsmith and Butcher workstation tabs in JEI, REI and EMI (through BLib's viewer pages). Sharpening lists every
 * item the Metalsmith accepts as a weapon ({@link Sharpening#isWeapon}, so other mods' weapons and the
 * {@code sharpenable} tag are included), and the feast pages find each meat's items through {@link FeastMeat#of}.
 */
public final class WorkstationViewerPages {

    public static final ResourceLocation SHARPENING = ResourceLocation.fromNamespaceAndPath(Predator.MOD_ID, "sharpening");

    public static final ResourceLocation FEAST = ResourceLocation.fromNamespaceAndPath(Predator.MOD_ID, "hunters_feast");

    private WorkstationViewerPages() {}

    public static void register() {
        BLibViewers.registerCategory(
            new ViewerCategory(
                SHARPENING,
                Component.translatable("viewer.avp_predator.sharpening"),
                () -> new ItemStack(WrightBlocks.METALSMITH_TABLE.get()),
                () -> List.of(new ItemStack(WrightBlocks.METALSMITH_TABLE.get()))
            )
        );
        BLibViewers.registerPages(WorkstationViewerPages::sharpeningPages);

        BLibViewers.registerCategory(
            new ViewerCategory(
                FEAST,
                Component.translatable("viewer.avp_predator.feast"),
                () -> new ItemStack(PredatorBlockItems.HUNTERS_FEAST.get()),
                () -> List.of(new ItemStack(StonePieces.BUTCHER_BLOCK.get()))
            )
        );
        BLibViewers.registerPages(WorkstationViewerPages::feastPages);
    }

    /** A page per edge material: every weapon in, the same weapons honed out (the two slots cycle in step). */
    private static List<ViewerPage> sharpeningPages() {
        var weapons = HonorViewerPages.stacksWhere(Sharpening::isWeapon);

        if (weapons.isEmpty()) {
            return List.of();
        }

        var pages = new ArrayList<ViewerPage>();

        for (var edge : Sharpening.Edge.values()) {
            var honed = weapons.stream().map(weapon -> Sharpening.hone(weapon, edge)).toList();

            pages.add(
                new ViewerPage(
                    SHARPENING,
                    List.of(ViewerSlot.of(weapons), ViewerSlot.of(new ItemStack(edge.material()))),
                    List.of(
                        ViewerSlot.of(honed)
                            .withTooltip(Component.translatable("viewer.avp_predator.sharpening.replace").withStyle(ChatFormatting.GOLD))
                    ),
                    List.of(
                        Component.translatable("viewer.avp_predator.sharpening.edge", Sharpening.format(edge.bonus()), edge.hits()),
                        Component.translatable("viewer.avp_predator.sharpening.detail").withStyle(ChatFormatting.DARK_GRAY)
                    ),
                    0
                )
            );
        }

        return pages;
    }

    /** A page per meat: its cooked meats (3 each) and a jungle slab in, a feast of that meat out. */
    private static List<ViewerPage> feastPages() {
        var pages = new ArrayList<ViewerPage>();

        for (var meat : FeastMeat.values()) {
            var meats = new ArrayList<ItemStack>();
            var feasts = new ArrayList<ItemStack>();

            for (var stack : HonorViewerPages.stacksWhere(stack -> FeastMeat.of(stack) == meat)) {
                meats.add(stack.copyWithCount(FeastMeat.PER_FEAST));
                var feast = new ItemStack(PredatorBlockItems.HUNTERS_FEAST.get());
                feast.set(PredatorDataComponents.FEAST_MEATS.get(), List.of(stack.getItem()));
                feasts.add(feast);
            }

            if (meats.isEmpty()) {
                continue;
            }

            pages.add(
                new ViewerPage(
                    FEAST,
                    List.of(ViewerSlot.of(meats), ViewerSlot.of(new ItemStack(Items.JUNGLE_SLAB))),
                    List.of(ViewerSlot.of(feasts)),
                    List.of(
                        Component.translatable(
                            "viewer.avp_predator.feast.buff",
                            meat.effect().value().getDisplayName(),
                            FeastMeat.DURATION / 1200
                        ),
                        Component.translatable("viewer.avp_predator.feast.meats", FeastMeat.PER_FEAST, ButcherMenu.MEAT_SLOTS)
                            .withStyle(ChatFormatting.DARK_GRAY)
                    ),
                    0
                )
            );
        }

        return pages;
    }
}
