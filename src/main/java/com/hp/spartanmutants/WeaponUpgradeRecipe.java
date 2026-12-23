package com.hp.spartanmutants;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;

final class WeaponUpgradeRecipe extends ShapelessRecipe {
    static final RecipeSerializer<WeaponUpgradeRecipe> SERIALIZER = new Serializer();
    private final Ingredient base;
    private final Ingredient trophy;
    private final ItemStack result;

    private WeaponUpgradeRecipe(Ingredient base, Ingredient trophy, ItemStack result) {
        super("", CraftingBookCategory.EQUIPMENT, result, NonNullList.of(Ingredient.EMPTY, base, trophy));
        this.base = base;
        this.trophy = trophy;
        this.result = result;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        for (ItemStack weapon : input.items()) {
            if (!base.test(weapon)) continue;
            // 和原版锻造一样继承底材组件，避免把巨人之锤等战利品的状态带入武器。
            ItemStack upgraded = weapon.transmuteCopy(result.getItem(), result.getCount());
            upgraded.applyComponents(result.getComponentsPatch());
            // 不同材料的耐久上限不同，按比例折算损耗，濒坏武器至少剩一次使用机会。
            if (weapon.getMaxDamage() > 0 && upgraded.getMaxDamage() > 0) {
                int damage = (int) Math.round((double) weapon.getDamageValue() * upgraded.getMaxDamage()
                        / weapon.getMaxDamage());
                upgraded.setDamageValue(Math.min(damage, upgraded.getMaxDamage() - 1));
            }
            return upgraded;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    private static final class Serializer implements RecipeSerializer<WeaponUpgradeRecipe> {
        private static final MapCodec<WeaponUpgradeRecipe> CODEC = RecordCodecBuilder.mapCodec(builder ->
                builder.group(
                        Ingredient.CODEC_NONEMPTY.fieldOf("base").forGetter(recipe -> recipe.base),
                        Ingredient.CODEC_NONEMPTY.fieldOf("trophy").forGetter(recipe -> recipe.trophy),
                        ItemStack.STRICT_CODEC.fieldOf("result").forGetter(recipe -> recipe.result)
                ).apply(builder, WeaponUpgradeRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, WeaponUpgradeRecipe> STREAM_CODEC =
                ByteBufCodecs.fromCodecWithRegistries(CODEC.codec());

        @Override public MapCodec<WeaponUpgradeRecipe> codec() { return CODEC; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, WeaponUpgradeRecipe> streamCodec() { return STREAM_CODEC; }
    }
}
