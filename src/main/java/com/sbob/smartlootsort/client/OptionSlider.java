package com.sbob.smartlootsort.client;

import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;

/**
 * Slider for an integer option in the inclusive range [min, max].
 */
public final class OptionSlider extends AbstractSliderButton {
    private final int min;
    private final int max;
    private final IntFunction<Component> labelFactory;
    private final IntConsumer onChange;

    public OptionSlider(int x, int y, int width, int height, int min, int max, int initialValue,
            IntFunction<Component> labelFactory, IntConsumer onChange) {
        super(x, y, width, height, Component.empty(), fractionOf(initialValue, min, max));
        this.min = min;
        this.max = max;
        this.labelFactory = labelFactory;
        this.onChange = onChange;
        this.updateMessage();
    }

    public int intValue() {
        if (this.max <= this.min) {
            return this.min;
        }
        return this.min + (int) Math.round(this.value * (this.max - this.min));
    }

    /** Sets the displayed value without firing the change callback. */
    public void setIntValue(int value) {
        this.value = fractionOf(value, this.min, this.max);
        this.updateMessage();
    }

    private static double fractionOf(int value, int min, int max) {
        int clamped = Math.max(min, Math.min(max, value));
        return max <= min ? 0.0 : (clamped - min) / (double) (max - min);
    }

    @Override
    protected void updateMessage() {
        this.setMessage(this.labelFactory.apply(this.intValue()));
    }

    @Override
    protected void applyValue() {
        // Snap the slider to whole numbers so the label always matches the stored value.
        this.value = fractionOf(this.intValue(), this.min, this.max);
        this.updateMessage();
        if (this.onChange != null) {
            this.onChange.accept(this.intValue());
        }
    }
}
