package com.kistaj.uncraft;

import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;

import java.util.List;

public class UncraftMod implements ModInitializer {
    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(Commands.literal("uncraft")
                .executes(this::executeUncraft));
        });
    }

    private int executeUncraft(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = context.getSource().getPlayer();
        if (player == null) return 0;

        ItemStack heldStack = player.getMainHandItem();
        if (heldStack.isEmpty()) {
            player.sendSystemMessage(Component.literal("Возьмите предмет в руку для разбора."));
            return 0;
        }

        if (heldStack.isDamaged()) {
            player.sendSystemMessage(Component.literal("Нельзя разобрать повреждённый предмет."));
            return 0;
        }

        RecipeManager recipeManager = context.getSource().getServer().getRecipeManager();
        for (RecipeHolder<?> holder : recipeManager.getRecipes()) {
            if (holder.value() instanceof CraftingRecipe recipe) {
                ItemStack result = recipe.assemble(null, context.getSource().getServer().registryAccess());
                if (!result.isEmpty() && ItemStack.isSameItem(result, heldStack) && heldStack.getCount() >= result.getCount()) {
                    List<Ingredient> ingredients = recipe.placementInfo().ingredients();
                    if (ingredients.isEmpty()) continue;

                    heldStack.shrink(result.getCount());
                    for (Ingredient ingredient : ingredients) {
                        ingredient.items().findFirst().ifPresent(itemHolder -> {
                            ItemStack returnItem = new ItemStack(itemHolder.value(), 1);
                            if (!player.getInventory().add(returnItem)) {
                                player.drop(returnItem, false, null);
                            }
                        });
                    }
                    player.sendSystemMessage(Component.literal("Предмет успешно разобран!"));
                    return 1;
                }
            }
        }

        player.sendSystemMessage(Component.literal("Рецепт для этого предмета не найден."));
        return 0;
    }
}
