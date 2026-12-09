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
 * The worshipper warriors' shields (leather oval and war-painted drone head; warrior drops only). They block like
 * vanilla's shield through BLib's shield hooks: full block from the front, wear on every block, disabled for 5 seconds
 * by an axe or shield-breaker and 3 by an explosion. Held and blocking models switch on the {@code blocking} property.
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
