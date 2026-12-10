package fr.frinn.custommachinery.client.screen.creation.gui.builder;

import fr.frinn.custommachinery.api.guielement.GuiElementType;
import fr.frinn.custommachinery.client.screen.BaseScreen;
import fr.frinn.custommachinery.client.screen.creation.MachineEditScreen;
import fr.frinn.custommachinery.client.screen.creation.gui.GuiElementBuilderPopup;
import fr.frinn.custommachinery.client.screen.creation.gui.IGuiElementBuilder;
import fr.frinn.custommachinery.client.screen.creation.gui.MutableProperties;
import fr.frinn.custommachinery.client.screen.popup.PopupScreen;
import fr.frinn.custommachinery.common.guielement.EnergyGuiElement;
import fr.frinn.custommachinery.common.guielement.ProgressBarGuiElement.Orientation;
import fr.frinn.custommachinery.common.init.CMRegistration;
import fr.frinn.custommachinery.impl.guielement.AbstractGuiElement.Properties;
import fr.frinn.custommachinery.impl.util.TextureInfo;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.GridLayout.RowHelper;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

public class EnergyGuiElementBuilder implements IGuiElementBuilder<EnergyGuiElement> {

    @Override
    public GuiElementType<EnergyGuiElement> type() {
        return CMRegistration.ENERGY_GUI_ELEMENT.get();
    }

    @Override
    public EnergyGuiElement make(Properties properties, @Nullable EnergyGuiElement from) {
        if(from != null)
            return new EnergyGuiElement(properties, from.getEmptyTexture(), from.getFilledTexture(), from.getOrientation(), from.highlight());
        else
            return new EnergyGuiElement(properties, EnergyGuiElement.BASE_ENERGY_STORAGE_EMPTY_TEXTURE, EnergyGuiElement.BASE_ENERGY_STORAGE_FILLED_TEXTURE, Orientation.TOP, true);
    }

    @Override
    public PopupScreen makeConfigPopup(MachineEditScreen parent, MutableProperties properties, @Nullable EnergyGuiElement from, Consumer<EnergyGuiElement> onFinish) {
        return new EnergyGuiElementBuilderPopup(parent, properties, from, onFinish);
    }

    public static class EnergyGuiElementBuilderPopup extends GuiElementBuilderPopup<EnergyGuiElement> {

        private TextureInfo textureEmpty = EnergyGuiElement.BASE_ENERGY_STORAGE_EMPTY_TEXTURE;
        private TextureInfo textureFilled = EnergyGuiElement.BASE_ENERGY_STORAGE_FILLED_TEXTURE;
        private CycleButton<Orientation> orientation;
        private Checkbox highlight;

        public EnergyGuiElementBuilderPopup(BaseScreen parent, MutableProperties properties, @Nullable EnergyGuiElement from, Consumer<EnergyGuiElement> onFinish) {
            super(parent, properties, from, onFinish);
            if(from != null) {
                this.textureEmpty = from.getEmptyTexture();
                this.textureFilled = from.getFilledTexture();
            }
        }

        @Override
        public EnergyGuiElement makeElement() {
            return new EnergyGuiElement(this.properties.build(), this.textureEmpty, this.textureFilled, this.orientation.getValue(), this.highlight.selected());
        }

        @Override
        public void addWidgets(PropertiesListBuilder builder) {
            builder.addEmptyTexture(texture -> this.textureEmpty = texture, this.textureEmpty);
            builder.addFilledTexture(texture -> this.textureFilled = texture, this.textureFilled);
            builder.addPriority();
            this.orientation = builder.addOrientation(this.baseElement != null ? this.baseElement.getOrientation() : Orientation.TOP);
            this.highlight = builder.addCheckBox(Component.translatable("custommachinery.gui.creation.gui.highlight"), this.baseElement == null || this.baseElement.highlight());
        }
    }
}
