package com.sbob.smartlootsort.client;

import java.util.function.IntConsumer;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;

/**
 * Slider for a single RGB channel, representing an integer value from 0 to 255.
 */
public final class RGBSlider extends AbstractSliderButton {
    private final String label;
    private final IntConsumer onChange;

    public RGBSlider(int x, int y, int width, int height, String label, int initialValue, IntConsumer onChange) {
        super(x, y, width, height, Component.empty(), Math.max(0, Math.min(255, initialValue)) / 255.0);
        this.label = label;
        this.onChange = onChange;
        this.updateMessage();
    }

    public int rgbValue() {
        return (int) Math.round(this.value * 255.0);
    }

    /** Sets the displayed value without firing the change callback. */
    public void setRgbValue(int value) {
        this.value = Math.max(0, Math.min(255, value)) / 255.0;
        this.updateMessage();
    }

    @Override
    protected void updateMessage() {
        this.setMessage(Component.literal(this.label + ": " + this.rgbValue()));
    }

    @Override
    protected void applyValue() {
        if (this.onChange != null) {
            this.onChange.accept(this.rgbValue());
        }
    }
}
