package com.hp.spartanmutants;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.TransmuteRecipe;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;

final class WeaponUpgradeRecipe extends ShapelessRecipe {
    private static final MapCodec<WeaponUpgradeRecipe> CODEC = RecordCodecBuilder.mapCodec(builder ->
            builder.group(
                    com.mojang.serialization.Codec.lazyInitialized(() -> Ingredient.CODEC).fieldOf("base").forGetter(recipe -> recipe.base),
                    com.mojang.serialization.Codec.lazyInitialized(() -> Ingredient.CODEC).fieldOf("trophy").forGetter(recipe -> recipe.trophy),
                    ItemStackTemplate.CODEC.fieldOf("result").forGetter(recipe -> recipe.result)
            ).apply(builder, WeaponUpgradeRecipe::new));
    static final RecipeSerializer<WeaponUpgradeRecipe> SERIALIZER =
            new RecipeSerializer<>(CODEC, ByteBufCodecs.fromCodecWithRegistries(CODEC.codec()));
    private final Ingredient base;
    private final Ingredient trophy;
    private final ItemStackTemplate result;

    private WeaponUpgradeRecipe(Ingredient base, Ingredient trophy, ItemStackTemplate result) {
        super(new Recipe.CommonInfo(true), new CraftingRecipe.CraftingBookInfo(CraftingBookCategory.EQUIPMENT, ""),
                result, List.of(base, trophy));
        this.base = base;
        this.trophy = trophy;
        this.result = result;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        for (ItemStack weapon : input.items()) {
            if (!base.test(weapon)) continue;
            // 和原版锻造一样继承底材组件，避免把巨人之锤等战利品的状态带入武器。
            ItemStack upgraded = TransmuteRecipe.createWithOriginalComponents(result, weapon);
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
    @SuppressWarnings("unchecked")
    public RecipeSerializer<ShapelessRecipe> getSerializer() {
        return (RecipeSerializer<ShapelessRecipe>) (RecipeSerializer<?>) SERIALIZER;
    }

}
