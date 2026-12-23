package com.hp.spartanmutants;

import java.util.ArrayList;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.registries.DeferredHolder;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.xiyu.spartanweaponryunofficial.api.SpartanWeaponryAPI;
import org.xiyu.spartanweaponryunofficial.api.SpartanWeaponryAPI.WeaponItemType;
import org.xiyu.spartanweaponryunofficial.api.WeaponMaterial;
import org.xiyu.spartanweaponryunofficial.api.WeaponTraits;
import org.xiyu.spartanweaponryunofficial.api.tags.ModWeaponTraitTags;
import org.xiyu.spartanweaponryunofficial.api.trait.WeaponTrait;
import org.xiyu.spartanweaponryunofficial.init.ModCreativeTabs;

@Mod(Spartanmutants.MOD_ID)
public final class Spartanmutants {
    public static final String MOD_ID = "spartanmutants";

    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, MOD_ID);
    static final DeferredHolder<MobEffect, MobEffect> FRACTURE = EFFECTS.register("fracture", () ->
            new MobEffect(MobEffectCategory.HARMFUL, 0xB5A285) {}.addAttributeModifier(Attributes.ARMOR,
                    Identifier.fromNamespaceAndPath(MOD_ID, "fracture"), -4, AttributeModifier.Operation.ADD_VALUE));
    static final DeferredHolder<MobEffect, MobEffect> STUN = EFFECTS.register("stun", () ->
            new MobEffect(MobEffectCategory.HARMFUL, 0xFFD25B) {}.addAttributeModifier(Attributes.MOVEMENT_SPEED,
                    Identifier.fromNamespaceAndPath(MOD_ID, "stun"), -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    public static boolean stunned(LivingEntity entity) {
        return entity.hasEffect(STUN);
    }

    enum Family {
        RIB("splinter"), LIMB("extension"), SHOULDER("shatter"), PELVIS("ricochet"), SKULL("concussion"),
        HULK("hulk", "tremor", 1920, 3.5F, 10),
        CREEPER("creeper", "detonate", 1360, 3.0F, 12),
        ENDER("endersoul", "rift", 1560, 3.0F, 20);

        final String material;
        final String trait;
        final int durability;
        final float damage;
        final int enchantability;

        Family(String trait) {
            this("mutant_bone", trait, 1180, 2.5F, 16);
        }

        boolean bone() { return material.equals("mutant_bone"); }

        static Family bonePart(WeaponItemType type) {
            return switch (type) {
                case DAGGER, RAPIER, THROWING_KNIFE, KATANA, SABER, LONGBOW, SCYTHE -> RIB;
                case LONGSWORD, SPEAR, PIKE, LANCE, QUARTERSTAFF, JAVELIN, GLAIVE -> LIMB;
                case PARRYING_DAGGER, GREATSWORD, BATTLEAXE, HALBERD, TOMAHAWK -> SHOULDER;
                case HEAVY_CROSSBOW, BOOMERANG -> PELVIS;
                case BATTLE_HAMMER, WARHAMMER, FLANGED_MACE -> SKULL;
            };
        }

        Family(String material, String trait, int durability, float damage, int enchantability) {
            this.material = material;
            this.trait = trait;
            this.durability = durability;
            this.damage = damage;
            this.enchantability = enchantability;
        }

        WeaponMaterial createMaterial() {
            return WeaponMaterial.builder(material, MOD_ID)
                    .durability(durability).speed(8.0F).baseDamage(damage).enchantability(enchantability)
                    .incorrectBlocksForDrops(BlockTags.INCORRECT_FOR_DIAMOND_TOOL)
                    .repairTag(WeaponMaterial.DIAMOND.getRepairTag())
                    .traitsTag(ModWeaponTraitTags.create(MOD_ID, bone() ? material + "_" + trait : material)).build();
        }
    }

    public Spartanmutants(IEventBus bus) {
        EFFECTS.register(bus);
        SpartanWeaponryAPI.assertAPIVersion(MOD_ID, 15);
        DeferredRegister<WeaponTrait> traits = DeferredRegister.create(WeaponTraits.REGISTRY_KEY, MOD_ID);
        DeferredRegister<RecipeSerializer<?>> recipes = DeferredRegister.create(Registries.RECIPE_SERIALIZER, MOD_ID);
        recipes.register("weapon_upgrade", () -> WeaponUpgradeRecipe.SERIALIZER);
        recipes.register(bus);
        var items = DeferredRegister.createItems(MOD_ID);
        List<DeferredItem<Item>> entries = new ArrayList<>();
        for (Family family : Family.values()) {
            traits.register(family.trait, () -> new MutantTrait(family));
            WeaponMaterial material = family.createMaterial();
            for (WeaponItemType type : WeaponItemType.values()) {
                if (family.bone() && family != Family.bonePart(type)) continue;
                entries.add(items.registerItem(family.material + "_" + type.getSerializedName(),
                        properties -> SpartanWeaponryAPI.createWeapon(type, material, properties)));
            }
        }
        traits.register(bus);
        items.register(bus);
        var icon = entries.stream().filter(item -> item.getId().getPath().equals("creeper_greatsword"))
                .findFirst().orElseThrow();
        DeferredRegister<CreativeModeTab> tabs = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);
        tabs.register(MOD_ID, () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.spartanmutants"))
                .icon(() -> new ItemStack(icon.get()))
                .displayItems((parameters, output) -> entries.forEach(entry -> output.accept(entry.get())))
                .withTabsBefore(ModCreativeTabs.MODDED.getKey())
                .withTabsAfter(ModCreativeTabs.ARROWS_BOLTS.getKey()).build());
        tabs.register(bus);
        NeoForge.EVENT_BUS.addListener(MutantTrait::onUse);
        NeoForge.EVENT_BUS.addListener(MutantTrait::beforeHit);
        NeoForge.EVENT_BUS.addListener(MutantTrait::afterHit);
    }
}
