package fr.frinn.custommachinery.client.integration.jei.element;

import fr.frinn.custommachinery.api.crafting.IMachineRecipe;
import fr.frinn.custommachinery.api.integration.jei.IJEIElementRenderer;
import fr.frinn.custommachinery.client.render.ProgressArrowRenderer;
import fr.frinn.custommachinery.common.guielement.ProgressBarGuiElement;
import fr.frinn.custommachinery.common.guielement.ProgressBarGuiElement.Unit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class ProgressGuiElementJeiRenderer implements IJEIElementRenderer<ProgressBarGuiElement> {

    @Override
    public void renderElementInJEI(GuiGraphicsExtractor graphics, ProgressBarGuiElement element, IMachineRecipe recipe, int mouseX, int mouseY) {
        if(Minecraft.getInstance().level == null)
            return;
        ProgressArrowRenderer.renderProgressArrow(graphics, element, element.getX(), element.getY(), recipe.getRecipeTime() <= 0 ? 0 : (double) (Minecraft.getInstance().level.getGameTime() % recipe.getRecipeTime()) / recipe.getRecipeTime());
    }

    @Override
    public List<Component> getJEITooltips(ProgressBarGuiElement element, IMachineRecipe recipe) {
        List<Component> tooltips = new ArrayList<>(element.getTooltips());
        if(recipe.getRecipeTime() > 0) {
            if(element.getUnit() == Unit.TICKS) {
                if(recipe.getRecipeTime() == 1)
                    tooltips.add(Component.translatable("custommachinery.jei.recipe.time.tick"));
                else
                    tooltips.add(Component.translatable("custommachinery.jei.recipe.time.ticks", recipe.getRecipeTime()));
            } else
                tooltips.add(Component.translatable("custommachinery.jei.recipe.time.seconds", BigDecimal.valueOf(recipe.getRecipeTime() / 20.0).stripTrailingZeros().toPlainString()));
        } else
            tooltips.add(Component.translatable("custommachinery.jei.recipe.instant"));
        return tooltips;
    }
}
