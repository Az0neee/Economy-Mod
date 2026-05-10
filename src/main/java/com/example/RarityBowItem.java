package com.example;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;

public class RarityBowItem extends BowItem {
    private final RarityHelper.Rarity rarity;
    private final String baseDescId;
    private final int rarityDurability;
    private final float attackDamage;
    private final float attackSpeed;

    public RarityBowItem(Item baseItem, RarityHelper.Rarity rarity, Item.Properties props) {
        super(props.defaultDurability(
            RarityJsonConfig.getItemDurability(baseItem, rarity)
        ));
        this.rarity = rarity;
        this.baseDescId = baseItem.getDescriptionId();
        this.rarityDurability = RarityJsonConfig.getItemDurability(baseItem, rarity);
        this.attackDamage = RarityJsonConfig.getAttackDamage(baseItem, rarity, 1.0f);
        this.attackSpeed = RarityJsonConfig.getAttackSpeed(baseItem, rarity, -1.0f);
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(baseDescId)
            .append(Component.literal(" "))
            .append(Component.translatable("rarity." + EconomyMod.MODID + "." + rarity.name().toLowerCase()).withStyle(rarity.color));
    }

    @Override
    public int getMaxDamage(ItemStack stack) {
        return rarityDurability;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot == EquipmentSlot.MAINHAND) {
            return ImmutableMultimap.of(
                Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", attackDamage, AttributeModifier.Operation.ADDITION),
                Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier", attackSpeed, AttributeModifier.Operation.ADDITION)
            );
        }
        return super.getDefaultAttributeModifiers(slot);
    }
}
