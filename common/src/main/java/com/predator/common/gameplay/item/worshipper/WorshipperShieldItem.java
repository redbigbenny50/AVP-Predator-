package com.predator.common.gameplay.item.worshipper;

import com.blib.api.common.shield.v1.BLibShieldConfig;
import com.blib.api.common.shield.v1.BLibShieldItem;
import com.blib.api.common.shield.v1.BlockResult;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Nov 8 - the worshipper warriors' shields: the narrow oval of stretched leather, and the war-painted drone head (the
 * avp_predator copy of avp_alien's drone head shield - it needs nothing from avp_alien). [stated] Warrior drops only.
 * <p>
 * Blocks exactly like vanilla's shield through BLib's shield hooks (the same way avp_alien's head shields do): full
 * block from the front, wear on every block, an axe or a shield-breaker puts it down for 5 seconds, an explosion for 3.
 * The held and blocking positions are the {@code models/item/<shield>.json} pair, switched by the {@code blocking} item
 * property.
 */
public class WorshipperShieldItem extends Item implements BLibShieldItem {

    private static final BLibShieldConfig CONFIG = new BLibShieldConfig(72000, 180.0F, SoundEvents.SHIELD_BLOCK);

    public WorshipperShieldItem(Properties properties) {
        super(properties);
    }

    @Override
    public BLibShieldConfig getShieldConfig() {
        return CONFIG;
    }

    @Override
    public BlockResult onBlocked(LivingEntity user, ItemStack stack, DamageSource source, float damage) {
        var slot = user.getOffhandItem() == stack ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND;
        stack.hurtAndBreak((int) Math.max(1, Math.ceil(damage)), user, slot);

        if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            return BlockResult.blockedAndDisabled(60);
        }

        if (
            source.getDirectEntity() instanceof LivingEntity attacker
                && (attacker.getMainHandItem().getItem() instanceof AxeItem || attacker.canDisableShield())
        ) {
            return BlockResult.blockedAndDisabled(100);
        }

        return BlockResult.fullBlock();
    }
}
