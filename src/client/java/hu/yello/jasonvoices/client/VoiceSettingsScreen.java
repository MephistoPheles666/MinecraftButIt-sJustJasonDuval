package hu.yello.jasonvoices.client;

import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.layouts.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.*;

public final class VoiceSettingsScreen extends Screen {
    private final Screen parent;
    private LinearLayout layout;
    public VoiceSettingsScreen(Screen parent) {super(Component.literal("Jason Voices"));this.parent=parent;}
    private static Component toggleLabel() {
        return Component.translatable(JasonVoicesClient.enabled()?"jasonvoices.voices_on":"jasonvoices.voices_off");
    }
    @Override protected void init() {
        layout=LinearLayout.vertical().spacing(12);
        layout.defaultCellSetting().alignHorizontallyCenter();
        layout.addChild(new StringWidget(title,font));
        layout.addChild(Button.builder(toggleLabel(),button->{
            JasonVoicesClient.setEnabled(!JasonVoicesClient.enabled());
            button.setMessage(toggleLabel());
        }).width(240).build());
        layout.addChild(new MultiLineTextWidget(Component.translatable("jasonvoices.help"),font)
            .setMaxWidth(Math.max(100,Math.min(300,width-40))).setCentered(true));
        layout.addChild(Button.builder(CommonComponents.GUI_DONE,button->onClose()).width(240).build());
        layout.visitWidgets(this::addRenderableWidget);
        repositionElements();
    }
    @Override protected void repositionElements() {
        layout.arrangeElements();FrameLayout.centerInRectangle(layout,getRectangle());
    }
    @Override public void onClose() {minecraft.gui.setScreen(parent);}
}
