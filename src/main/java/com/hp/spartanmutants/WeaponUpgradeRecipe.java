package com.hp.spartanmutants;

import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;

final class WeaponUpgradeRecipe extends ShapelessRecipe {
    static final RecipeSerializer<WeaponUpgradeRecipe> SERIALIZER = new Serializer();
    private final Ingredient base;
    private final Ingredient trophy;
    private final ItemStack result;

    private WeaponUpgradeRecipe(ResourceLocation id, Ingredient base, Ingredient trophy, ItemStack result) {
        super(id, "", CraftingBookCategory.EQUIPMENT, result, NonNullList.of(Ingredient.EMPTY, base, trophy));
        this.base = base;
        this.trophy = trophy;
        this.result = result;
    }

    @Override
    public ItemStack assemble(CraftingContainer input, RegistryAccess registries) {
        for (int slot = 0; slot < input.getContainerSize(); slot++) {
            ItemStack weapon = input.getItem(slot);
            if (!base.test(weapon)) continue;
            // 和原版锻造一样继承底材数据，避免把巨人之锤等战利品的状态带入武器。
            ItemStack upgraded = result.copy();
            if (weapon.hasTag()) upgraded.setTag(weapon.getTag().copy());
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
        @Override
        public WeaponUpgradeRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new WeaponUpgradeRecipe(id, Ingredient.fromJson(json.get("base")), Ingredient.fromJson(json.get("trophy")),
                    ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result")));
        }

        @Override
        public WeaponUpgradeRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            return new WeaponUpgradeRecipe(id, Ingredient.fromNetwork(buffer), Ingredient.fromNetwork(buffer), buffer.readItem());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buffer, WeaponUpgradeRecipe recipe) {
            recipe.base.toNetwork(buffer);
            recipe.trophy.toNetwork(buffer);
            buffer.writeItem(recipe.result);
        }
    }
}
