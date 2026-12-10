package fr.frinn.custommachinery.client.screen.creation.gui.builder;

import fr.frinn.custommachinery.api.guielement.GuiElementType;
import fr.frinn.custommachinery.client.screen.BaseScreen;
import fr.frinn.custommachinery.client.screen.creation.MachineEditScreen;
import fr.frinn.custommachinery.client.screen.creation.gui.GuiElementBuilderPopup;
import fr.frinn.custommachinery.client.screen.creation.gui.IGuiElementBuilder;
import fr.frinn.custommachinery.client.screen.creation.gui.MutableProperties;
import fr.frinn.custommachinery.client.screen.popup.PopupScreen;
import fr.frinn.custommachinery.client.screen.widget.IntegerEditBox;
import fr.frinn.custommachinery.common.guielement.BarGuiElement;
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

public class BarGuiElementBuilder implements IGuiElementBuilder<BarGuiElement> {

    @Override
    public GuiElementType<BarGuiElement> type() {
        return CMRegistration.BAR_GUI_ELEMENT.get();
    }

    @Override
    public BarGuiElement make(Properties properties, @Nullable BarGuiElement from) {
        if(from != null)
            return new BarGuiElement(properties, from.getMin(), from.getMax(), from.isHighlight(), from.getOrientation(), from.getEmptyTexture(), from.getFilledTexture());
        else
            return new BarGuiElement(properties, 0, 1000, true, Orientation.TOP, BarGuiElement.BASE_EMPTY_TEXTURE, BarGuiElement.BASE_FILLED_TEXTURE);
    }

    @Override
    public PopupScreen makeConfigPopup(MachineEditScreen parent, MutableProperties properties, @Nullable BarGuiElement from, Consumer<BarGuiElement> onFinish) {
        return new BarGuiElementBuilderPopup(parent, properties, from, onFinish);
    }

    public static class BarGuiElementBuilderPopup extends GuiElementBuilderPopup<BarGuiElement> {

        private IntegerEditBox min;
        private IntegerEditBox max;
        private Checkbox highlight;
        private CycleButton<Orientation> orientation;
        private TextureInfo emptyTexture = BarGuiElement.BASE_EMPTY_TEXTURE;
        private TextureInfo filledTexture = BarGuiElement.BASE_FILLED_TEXTURE;

        public BarGuiElementBuilderPopup(BaseScreen parent, MutableProperties properties, @Nullable BarGuiElement from, Consumer<BarGuiElement> onFinish) {
            super(parent, properties, from, onFinish);
            if(from != null) {
                this.emptyTexture = from.getEmptyTexture();
                this.filledTexture = from.getFilledTexture();
            }
        }

        @Override
        public BarGuiElement makeElement() {
            return new BarGuiElement(this.properties.build(), this.min.intValue(), this.max.intValue(), this.highlight.selected(), this.orientation.getValue(), this.emptyTexture, this.filledTexture);
        }

        @Override
        public Component canCreate() {
            if(this.properties.getId().isEmpty())
                return Component.translatable("custommachinery.gui.creation.gui.id.missing");
            return super.canCreate();
        }

        @Override
        public void addWidgets(PropertiesListBuilder builder) {
            builder.addEmptyTexture(texture -> this.emptyTexture = texture, this.emptyTexture);
            builder.addFilledTexture(texture -> this.filledTexture = texture, this.filledTexture);
            builder.addId();
            builder.addPriority();
            this.min = builder.addProperty(Component.translatable("custommachinery.gui.creation.gui.bar.min"), new IntegerEditBox(this.font, 0, 0, 100, 20, Component.translatable("custommachinery.gui.creation.gui.bar.min")));
            this.max = builder.addProperty(Component.translatable("custommachinery.gui.creation.gui.bar.max"), new IntegerEditBox(this.font, 0, 0, 100, 20, Component.translatable("custommachinery.gui.creation.gui.bar.max")));
            if(this.baseElement != null) {
                this.min.setValue("" + this.baseElement.getMin());
                this.max.setValue("" + this.baseElement.getMax());
            }
            this.highlight = builder.addCheckBox(Component.translatable("custommachinery.gui.creation.gui.highlight"), this.baseElement == null || this.baseElement.isHighlight());
            this.orientation = builder.addOrientation(this.baseElement != null ? this.baseElement.getOrientation() : Orientation.TOP);
        }
    }
}
