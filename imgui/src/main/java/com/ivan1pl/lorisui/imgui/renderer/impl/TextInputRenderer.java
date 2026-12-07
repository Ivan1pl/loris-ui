package com.ivan1pl.lorisui.imgui.renderer.impl;

import com.ivan1pl.lorisui.api.component.TextInput;
import com.ivan1pl.lorisui.api.component.style.TextInputStyle;
import com.ivan1pl.lorisui.api.resolver.BundleKeyResolver;
import com.ivan1pl.lorisui.imgui.ImGuiFont;
import com.ivan1pl.lorisui.imgui.renderer.Renderer;
import com.ivan1pl.lorisui.imgui.renderer.RendererProvider;
import imgui.ImGui;
import imgui.type.ImString;

public class TextInputRenderer extends Renderer<TextInput> {
    private final InputEditTracker editTracker = new InputEditTracker();

    @Override
    public void render(TextInput component, int w, int h, RendererProvider rendererProvider,
                       BundleKeyResolver bundleKeyResolver, boolean topLevel, boolean enableInput,
                       boolean ignoreMouseInput) {
        boolean enabled = component.isEnabled();
        TextInputStyle disabledStyle = enabled ? null : component.getDisabledStyle();
        TextInputStyle style = disabledStyle != null ? disabledStyle : component.getStyle();
        var styles = rendererProvider.getStyleApplier(style).applyStyles(style, rendererProvider);
        try {
            if (component.getFont() != null) {
                ((ImGuiFont) component.getFont()).useFont(() -> doRender(component, enableInput, enabled));
            } else {
                doRender(component, enableInput, enabled);
            }
        } finally {
            rendererProvider.getStyleApplier(style).popStyles(styles);
        }
    }

    private void doRender(TextInput component, boolean enableInput, boolean enabled) {
        ImGui.pushItemWidth(component.getWidth());
        try {
            String value = component.getValue();
            ImString imString = new ImString(value);
            imString.inputData.isResizable = true;
            InputTextResult result = InputKeyboardFocus.inputText(component, imString, 0, enableInput, enabled);
            InputEdit edit = editTracker.update(component, value, imString.get(), result);
            if (edit.edited() != null) {
                component.edit(edit.edited());
            }
            if (edit.committed() != null) {
                component.validateInput(edit.committed());
                // The committed text is the last one passed to the edit action, so when the commit changed or
                // rejected it, the edit action gets the text the input shows instead
                String committedValue = component.getValue();
                if (!committedValue.equals(edit.committed())) {
                    component.edit(committedValue);
                }
            }
            if (result.submitted()) {
                component.submit();
            }
        } finally {
            ImGui.popItemWidth();
        }
    }
}
