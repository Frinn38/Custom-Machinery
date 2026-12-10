package fr.frinn.custommachinery.client.screen.creation.gui.builder;

import fr.frinn.custommachinery.api.guielement.GuiElementType;
import fr.frinn.custommachinery.client.screen.BaseScreen;
import fr.frinn.custommachinery.client.screen.creation.MachineEditScreen;
import fr.frinn.custommachinery.client.screen.creation.gui.GuiElementBuilderPopup;
import fr.frinn.custommachinery.client.screen.creation.gui.IGuiElementBuilder;
import fr.frinn.custommachinery.client.screen.creation.gui.MutableProperties;
import fr.frinn.custommachinery.client.screen.popup.PopupScreen;
import fr.frinn.custommachinery.common.guielement.FuelGuiElement;
import fr.frinn.custommachinery.common.guielement.ProgressBarGuiElement.Orientation;
import fr.frinn.custommachinery.common.init.CMRegistration;
import fr.frinn.custommachinery.impl.guielement.AbstractGuiElement.Properties;
import fr.frinn.custommachinery.impl.util.TextureInfo;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.GridLayout.RowHelper;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

public class FuelGuiElementBuilder implements IGuiElementBuilder<FuelGuiElement> {

    @Override
    public GuiElementType<FuelGuiElement> type() {
        return CMRegistration.FUEL_GUI_ELEMENT.get();
    }

    @Override
    public FuelGuiElement make(Properties properties, @Nullable FuelGuiElement from) {
        if(from != null)
            return new FuelGuiElement(properties, from.getEmptyTexture(), from.getFilledTexture(), from.getOrientation());
        else
            return new FuelGuiElement(properties, FuelGuiElement.BASE_EMPTY_TEXURE, FuelGuiElement.BASE_FILLED_TEXTURE, Orientation.TOP);
    }

    @Override
    public PopupScreen makeConfigPopup(MachineEditScreen parent, MutableProperties properties, @Nullable FuelGuiElement from, Consumer<FuelGuiElement> onFinish) {
        return new FuelGuiElementBuilderPopup(parent, properties, from, onFinish);
    }

    public static class FuelGuiElementBuilderPopup extends GuiElementBuilderPopup<FuelGuiElement> {

        private TextureInfo textureEmpty = FuelGuiElement.BASE_EMPTY_TEXURE;
        private TextureInfo textureFilled = FuelGuiElement.BASE_FILLED_TEXTURE;
        private CycleButton<Orientation> orientation;

        public FuelGuiElementBuilderPopup(BaseScreen parent, MutableProperties properties, @Nullable FuelGuiElement from, Consumer<FuelGuiElement> onFinish) {
            super(parent, properties, from, onFinish);
            if(from != null) {
                this.textureEmpty = from.getEmptyTexture();
                this.textureFilled = from.getFilledTexture();
            }
        }

        @Override
        public FuelGuiElement makeElement() {
            return new FuelGuiElement(this.properties.build(), this.textureEmpty, this.textureFilled, this.orientation.getValue());
        }

        @Override
        public void addWidgets(PropertiesListBuilder builder) {
            builder.addEmptyTexture(texture -> this.textureEmpty = texture, this.textureEmpty);
            builder.addFilledTexture(texture -> this.textureFilled = texture, this.textureFilled);
            builder.addPriority();
            this.orientation = builder.addOrientation(this.baseElement != null ? this.baseElement.getOrientation() : Orientation.TOP);
        }
    }
}
