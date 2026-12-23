package com.hp.spartanmutants;

import java.util.ArrayList;
import java.util.Locale;
import java.util.function.Function;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.registries.RegistryObject;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import com.oblivioussp.spartanweaponry.api.SpartanWeaponryAPI;
import com.oblivioussp.spartanweaponry.api.WeaponMaterial;
import com.oblivioussp.spartanweaponry.api.WeaponTraits;
import com.oblivioussp.spartanweaponry.api.tags.ModWeaponTraitTags;
import com.oblivioussp.spartanweaponry.api.trait.WeaponTrait;
import com.oblivioussp.spartanweaponry.init.ModCreativeTabs;

@Mod(Spartanmutants.MOD_ID)
public final class Spartanmutants {
    public static final String MOD_ID = "spartanmutants";

    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, MOD_ID);
    static final RegistryObject<MobEffect> FRACTURE = EFFECTS.register("fracture", () ->
            new MobEffect(MobEffectCategory.HARMFUL, 0xB5A285) {}.addAttributeModifier(Attributes.ARMOR,
                    "654a6ea2-1104-434f-a81f-5c25de32f7a8", -4, AttributeModifier.Operation.ADDITION));
    static final RegistryObject<MobEffect> STUN = EFFECTS.register("stun", () ->
            new MobEffect(MobEffectCategory.HARMFUL, 0xFFD25B) {}.addAttributeModifier(Attributes.MOVEMENT_SPEED,
                    "6284ee14-e362-485b-a0c7-9d734e208211", -1, AttributeModifier.Operation.MULTIPLY_TOTAL));

    public static boolean stunned(LivingEntity entity) {
        return entity.hasEffect(STUN.get());
    }

    private enum WeaponItemType {
        DAGGER(SpartanWeaponryAPI::createDagger),
        PARRYING_DAGGER(SpartanWeaponryAPI::createParryingDagger),
        LONGSWORD(SpartanWeaponryAPI::createLongsword),
        KATANA(SpartanWeaponryAPI::createKatana),
        SABER(SpartanWeaponryAPI::createSaber),
        RAPIER(SpartanWeaponryAPI::createRapier),
        GREATSWORD(SpartanWeaponryAPI::createGreatsword),
        BATTLE_HAMMER(SpartanWeaponryAPI::createBattleHammer),
        WARHAMMER(SpartanWeaponryAPI::createWarhammer),
        SPEAR(SpartanWeaponryAPI::createSpear),
        HALBERD(SpartanWeaponryAPI::createHalberd),
        PIKE(SpartanWeaponryAPI::createPike),
        LANCE(SpartanWeaponryAPI::createLance),
        LONGBOW(SpartanWeaponryAPI::createLongbow),
        HEAVY_CROSSBOW(SpartanWeaponryAPI::createHeavyCrossbow),
        THROWING_KNIFE(SpartanWeaponryAPI::createThrowingKnife),
        TOMAHAWK(SpartanWeaponryAPI::createTomahawk),
        JAVELIN(SpartanWeaponryAPI::createJavelin),
        BOOMERANG(SpartanWeaponryAPI::createBoomerang),
        BATTLEAXE(SpartanWeaponryAPI::createBattleaxe),
        FLANGED_MACE(SpartanWeaponryAPI::createFlangedMace),
        GLAIVE(SpartanWeaponryAPI::createGlaive),
        QUARTERSTAFF(SpartanWeaponryAPI::createQuarterstaff),
        SCYTHE(SpartanWeaponryAPI::createScythe);

        final Function<WeaponMaterial, Item> factory;

        WeaponItemType(Function<WeaponMaterial, Item> factory) {
            this.factory = factory;
        }

        String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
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
            return new WeaponMaterial(material, MOD_ID, durability, 8.0F, damage, enchantability,
                    WeaponMaterial.DIAMOND.getRepairTag(),
                    ModWeaponTraitTags.create(MOD_ID, bone() ? material + "_" + trait : material)) {
                // 旧版斯巴达的自定义材料默认采掘等级为零，保留钻石底材的等级。
                @Override public int getLevel() { return Tiers.DIAMOND.getLevel(); }
            };
        }
    }

    public Spartanmutants() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        EFFECTS.register(bus);
        SpartanWeaponryAPI.assertAPIVersion(MOD_ID, 12);
        DeferredRegister<WeaponTrait> traits = DeferredRegister.create(WeaponTraits.REGISTRY_KEY, MOD_ID);
        DeferredRegister<RecipeSerializer<?>> recipes = DeferredRegister.create(Registries.RECIPE_SERIALIZER, MOD_ID);
        recipes.register("weapon_upgrade", () -> WeaponUpgradeRecipe.SERIALIZER);
        recipes.register(bus);
        DeferredRegister<Item> items = DeferredRegister.create(Registries.ITEM, MOD_ID);
        List<RegistryObject<Item>> entries = new ArrayList<>();
        for (Family family : Family.values()) {
            traits.register(family.trait, () -> new MutantTrait(family));
            WeaponMaterial material = family.createMaterial();
            for (WeaponItemType type : WeaponItemType.values()) {
                if (family.bone() && family != Family.bonePart(type)) continue;
                entries.add(items.register(family.material + "_" + type.getSerializedName(),
                        () -> type.factory.apply(material)));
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
                .withTabsBefore(ModCreativeTabs.MODDED.getId())
                .withTabsAfter(ModCreativeTabs.ARROWS_BOLTS.getId()).build());
        tabs.register(bus);
        MinecraftForge.EVENT_BUS.addListener(MutantTrait::onUse);
        MinecraftForge.EVENT_BUS.addListener(MutantTrait::onAttack);
        MinecraftForge.EVENT_BUS.addListener(MutantTrait::beforeHit);
        MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST, MutantTrait::afterHit);
    }
}
