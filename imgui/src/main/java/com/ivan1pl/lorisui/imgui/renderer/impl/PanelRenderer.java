package com.ivan1pl.lorisui.imgui.renderer.impl;

import com.ivan1pl.lorisui.api.component.*;
import com.ivan1pl.lorisui.api.component.style.Style;
import com.ivan1pl.lorisui.api.resolver.BundleKeyResolver;
import com.ivan1pl.lorisui.imgui.backend.TextureData;
import com.ivan1pl.lorisui.imgui.impl.ImGuiState;
import com.ivan1pl.lorisui.imgui.impl.KeyboardFocus;
import com.ivan1pl.lorisui.imgui.renderer.ImGuiColors;
import com.ivan1pl.lorisui.imgui.renderer.Renderer;
import com.ivan1pl.lorisui.imgui.renderer.RendererProvider;
import com.ivan1pl.lorisui.imgui.renderer.style.StyleApplier;
import imgui.ImDrawList;
import imgui.ImGui;
import imgui.ImGuiIO;
import imgui.flag.*;
import imgui.internal.ImGuiWindow;
import imgui.type.ImBoolean;

import java.io.IOException;
import java.util.NoSuchElementException;

public class PanelRenderer extends Renderer<Panel> {
    private static final int FLAGS_WINDOW =
            ImGuiWindowFlags.NoMove |
            ImGuiWindowFlags.NoTitleBar |
            ImGuiWindowFlags.NoResize |
            ImGuiWindowFlags.NoBackground |
            ImGuiWindowFlags.NoBringToFrontOnFocus;
    private static final int FLAGS_POPUP =
            ImGuiWindowFlags.NoMove |
            ImGuiWindowFlags.NoTitleBar |
            ImGuiWindowFlags.NoResize |
            ImGuiWindowFlags.NoBackground;
    private static final int FLAGS_CHILD =
            ImGuiWindowFlags.NoMove |
            ImGuiWindowFlags.NoTitleBar |
            ImGuiWindowFlags.NoResize |
            ImGuiWindowFlags.NoBackground;
    private static final int FLAGS_CHILD_WITH_BACKGROUND =
            ImGuiWindowFlags.NoMove |
            ImGuiWindowFlags.NoTitleBar |
            ImGuiWindowFlags.NoResize;
    private static final int FLAGS_LAYER =
            ImGuiWindowFlags.NoMove |
            ImGuiWindowFlags.NoTitleBar |
            ImGuiWindowFlags.NoResize |
            ImGuiWindowFlags.NoScrollbar |
            ImGuiWindowFlags.NoScrollWithMouse |
            ImGuiWindowFlags.NoBackground;
    private static final int CHILD_FLAGS_LAYER =
            ImGuiChildFlags.AutoResizeX |
            ImGuiChildFlags.AutoResizeY;
    private static final ImBoolean TRUE = new ImBoolean(true);
    // The scroll offset at which the window of a panel that takes the wheel rests, in the middle of a scroll range of
    // twice that, so the wheel can move the window either way
    private static final float WHEEL_REST = 1f;
    // Dear ImGui's own wheel step: this many lines of text sideways and vertically, but at most this part of the window
    private static final float WHEEL_STEP_LINES_X = 2f;
    private static final float WHEEL_STEP_LINES_Y = 5f;
    private static final float WHEEL_STEP_MAX_RATIO = 0.67f;

    private final StyleStack styleStack = new StyleStack();
    private final ImBoolean modalPopupOpen = new ImBoolean();
    private final PanelInputTracker panelInputTracker = new PanelInputTracker();
    private final PanelScrollTracker verticalScrollTracker = new PanelScrollTracker(PanelScrollTracker.Axis.VERTICAL);
    private final PanelScrollTracker horizontalScrollTracker =
            new PanelScrollTracker(PanelScrollTracker.Axis.HORIZONTAL);
    private int topLevelFrame = -1;
    private String previousTopLevelWindow;
    // Whether the top-level panel being drawn grabs the mouse wheel, which decides for every panel drawn inside it
    private boolean grabsMouseWheel = true;

    @Override
    public void render(Panel component, int w, int h, RendererProvider rendererProvider,
                       BundleKeyResolver bundleKeyResolver, boolean topLevel, boolean enableInput,
                       boolean parentIgnoresMouseInput) {
        if (!component.isOpen() && !topLevel) {
            return;
        }
        // Both reject an invalid supplied value, so they are read before anything is changed
        float opacity = component.getOpacity();
        float scrollSpeed = component.getScrollSpeed();
        int startDepth = styleStack.depth();
        for (Style style : component.getStyles()) {
            styleStack.pushStyle(style, rendererProvider);
        }
        // Read after the panel's styles, one of which may set the alpha too
        float alpha = PanelOpacity.alpha(ImGui.getStyle().getAlpha(), opacity);
        // An invisible panel is drawn like a visible one, but it and everything inside it take no input
        boolean takesInput = enableInput && PanelOpacity.isVisible(alpha);
        // A panel ignores mouse input by its own setting only, which applies to every window it begins and is passed
        // to its children, so a nested panel that takes mouse input still takes it
        boolean ignoreMouseInput = component.isIgnoreMouseInput();
        int inputFlags = WindowInputFlags.of(takesInput, ignoreMouseInput);
        boolean enclosingGrabsMouseWheel = grabsMouseWheel;
        if (topLevel) {
            grabsMouseWheel = component.isGrabsMouseWheel();
        }
        boolean wheelScrolls = grabsMouseWheel;
        ScrollDirection scrollDirection = component.getScrollDirection();
        boolean scrollsHorizontally = scrollsHorizontally(scrollDirection);
        boolean scrollsVertically = scrollsVertically(scrollDirection);
        // Dear ImGui scrolls every window at the same speed, so the panel's own window takes the wheel of a panel with
        // another speed, in place of its content window. The content window of a panel that scrolls only horizontally
        // has no vertical scroll range, so Dear ImGui would send the vertical wheel to a window that contains the
        // panel, and the panel's own window takes that wheel at any speed
        boolean mayTakeWheel = wheelScrolls && takesInput && !ignoreMouseInput;
        boolean scalesWheel = mayTakeWheel && scrollSpeed != 1f && scrollDirection != ScrollDirection.NONE;
        boolean takesWheel = scalesWheel || mayTakeWheel && scrollDirection == ScrollDirection.HORIZONTAL;
        // The own window of any panel can have a scroll range left from the frame before, in which it took the wheel
        int panelFlags = inputFlags | ImGuiWindowFlags.NoScrollbar;
        // The slot is set during every frame, so null means this panel and its children take no input
        KeyboardFocus frameKeyboardFocus = ImGuiState.keyboardFocus;
        KeyboardFocus keyboardFocus = takesInput ? frameKeyboardFocus : null;
        boolean popupScopePushed = false;
        ImGui.pushStyleVar(ImGuiStyleVar.Alpha, alpha);
        try {
            String id = component.getId() + "_panel";
            int imGuiId = ImGui.getID(id);
            int frame = ImGui.getFrameCount();
            if (component instanceof ModalPopup || component instanceof Popup) {
                if (component instanceof ModalPopup modalPopup && modalPopup.isOpen() && !ImGui.isPopupOpen(id)) {
                    ImGui.openPopup(id, ImGuiPopupFlags.MouseButtonLeft);
                } else if (component instanceof Popup popup && popup.isShouldOpen() && !ImGui.isPopupOpen(id)) {
                    ImGui.openPopup(id, ImGuiPopupFlags.MouseButtonLeft);
                    popup.setShouldOpen(false);
                }
                ImGui.setNextWindowPos(component.getX(w, h), component.getY(w, h), ImGuiCond.Always, 0f, 0f);
                ImGui.setNextWindowSize(component.getWidth(w, h), component.getHeight(w, h), ImGuiCond.Always);
                boolean open;
                int flags = FLAGS_POPUP | panelFlags;
                if (component instanceof ModalPopup) {
                    modalPopupOpen.set(component.isOpen());
                    open = ImGui.beginPopupModal(id, modalPopupOpen, flags);
                } else {
                    open = ImGui.beginPopup(id, flags);
                    ((Popup) component).getOpenSetter().accept(open);
                }
                if (!open) {
                    return;
                }
                // Also without input: an open popup keeps the keyboard focus from everything behind it
                frameKeyboardFocus.pushPopupScope();
                popupScopePushed = true;
            } else if (topLevel) {
                int flags = FLAGS_WINDOW | panelFlags;
                if (component.isOpen()) {
                    ImGui.setNextWindowPos(component.getX(w, h), component.getY(w, h), ImGuiCond.Always, 0f, 0f);
                    ImGui.setNextWindowSize(component.getWidth(w, h), component.getHeight(w, h), ImGuiCond.Always);
                    ImGui.begin(id, TRUE, flags);
                    drawAbovePreviousTopLevelPanel(id, frame);
                } else {
                    ImGui.setNextWindowPos(Integer.MAX_VALUE, Integer.MAX_VALUE, ImGuiCond.Always, 0f, 0f);
                    ImGui.setNextWindowSize(1, 1, ImGuiCond.Always);
                    ImGui.begin(id, TRUE, flags);
                    ImGui.end();
                    return;
                }
            } else {
                ImGui.beginChild(id, component.getWidth(w, h), component.getHeight(w, h), false,
                        FLAGS_CHILD | panelFlags);
            }
            float originX = ImGui.getCursorPosX();
            float originY = ImGui.getCursorPosY();
            // The wheel leaves this window off its rest offset for one frame, and so does a change of the rest offset,
            // so everything in it is drawn that much further right and lower and stays in place on the screen
            float posX = originX + ImGui.getScrollX();
            float posY = originY + ImGui.getScrollY();
            ImGui.setCursorPos(posX, posY);
            float horizontalWheel = 0f;
            float verticalWheel = 0f;
            if (takesWheel) {
                horizontalWheel = takeHorizontalWheel();
                verticalWheel = takeVerticalWheel();
            }
            // In the first frame without input, Dear ImGui still reports the hover of the frame before
            boolean hovered = takesInput && ImGui.isWindowHovered(ImGuiHoveredFlags.ChildWindows);
            // The hover action runs before the tooltip and the background are read, so its changes show at once
            Background background;
            if (component instanceof Button button) {
                ImGui.dummy(component.getWidth(w, h), component.getHeight(w, h));
                ImGui.setCursorPos(posX, posY);
                boolean mouseClicked = ImGui.isMouseClicked(ImGuiMouseButton.Left);
                // A held press keeps a button hovered, but not one without input; its release still ends the press
                boolean mouseDown = takesInput && ImGui.isKeyDown(ImGuiKey.MouseLeft);
                boolean mouseReleased = ImGui.isKeyReleased(ImGuiKey.MouseLeft);
                int focus = 0;
                if (keyboardFocus != null) {
                    focus = keyboardFocus.register(imGuiId, KeyboardFocus.Kind.BUTTON, button.isEnabled(), button);
                    if (hovered && mouseClicked) {
                        keyboardFocus.reportClick(imGuiId);
                    }
                }
                boolean focusLook = (focus & KeyboardFocus.FOCUS_LOOK) != 0;
                boolean active = panelInputTracker.update(button, imGuiId, frame, hovered, mouseClicked, mouseDown,
                        mouseReleased, focusLook, (focus & KeyboardFocus.ACTIVATE) != 0);
                background = button.getBackground(hovered || focusLook, active);
            } else {
                panelInputTracker.update(component, imGuiId, frame, hovered);
                background = component.getBackground();
            }
            Panel tooltip = component.getTooltip();
            if (hovered) {
                // A panel that ignores mouse input is not scrolled with the wheel, so the host keeps the wheel
                if (topLevel && wheelScrolls && !ignoreMouseInput) {
                    ImGuiState.hoveringScrollableWindow = true;
                }
                if (tooltip != null) {
                    ImGui.pushStyleColor(ImGuiCol.PopupBg, 0, 0, 0, 0);
                    ImGui.pushStyleColor(ImGuiCol.Border, 0, 0, 0, 0);
                    ImGui.pushStyleVar(ImGuiStyleVar.WindowBorderSize, 0.0f);
                    try {
                        ImGui.beginTooltip();
                        // Nothing in a tooltip takes input, so nothing in it can take keyboard focus either
                        render(tooltip, w, h, rendererProvider, bundleKeyResolver, false, false, ignoreMouseInput);
                        ImGui.endTooltip();
                    } finally {
                        ImGui.popStyleVar(1);
                        ImGui.popStyleColor(2);
                    }
                }
            }
            if (background != null) {
                switch (background) {
                    case Background.MaskedImage maskedImage -> {
                        TextureData texture = rendererProvider.loadTexture(maskedImage.getImage(),
                                maskedImage.getRedColor(), maskedImage.getGreenColor(), maskedImage.getBlueColor());
                        ImageMode imageMode = maskedImage.getImageMode();
                        ImGui.beginChild(id + "_bg", component.getWidth(w, h), component.getHeight(w, h), false,
                                FLAGS_CHILD | inputFlags);
                        rendererProvider.renderTexture(texture.id(), imageMode, component.getWidth(w, h),
                                component.getHeight(w, h), texture.width(), texture.height());
                        ImGui.endChild();
                    }
                    case Background.Image image -> {
                        TextureData texture = rendererProvider.loadTexture(image.getImage());
                        ImageMode imageMode = image.getImageMode();
                        ImGui.beginChild(id + "_bg", component.getWidth(w, h), component.getHeight(w, h), false,
                                FLAGS_CHILD | inputFlags);
                        rendererProvider.renderTexture(texture.id(), imageMode, component.getWidth(w, h),
                                component.getHeight(w, h), texture.width(), texture.height());
                        ImGui.endChild();
                    }
                    case Background.Color color -> {
                        ImGuiColors.pushStyleColor(ImGuiCol.ChildBg, color.getColor());
                        ImGui.beginChild(id + "_bg", component.getWidth(w, h), component.getHeight(w, h), false,
                                FLAGS_CHILD_WITH_BACKGROUND | inputFlags);
                        ImGui.dummy(component.getWidth(w, h), component.getHeight(w, h));
                        ImGui.popStyleColor(1);
                        ImGui.endChild();
                    }
                }
                ImGui.setCursorPos(posX, posY);
            }
            // The content always goes into a child, so that only the child scrolls and the panel's own window, with
            // its background, stays in place
            int width = component.getWidth(w, h);
            int height = component.getHeight(w, h);
            int paddingTop = component.getPaddingTop();
            int paddingBottom = component.getPaddingBottom();
            int paddingLeft = component.getPaddingLeft();
            int paddingRight = component.getPaddingRight();
            // A child window does not inherit its parent's NoInputs or NoMouseInputs flag.
            int contentFlags = FLAGS_CHILD | inputFlags | scrollFlags(scrollDirection);
            if (!wheelScrolls || scalesWheel) {
                // The wheel is not for the content window, which passes it on like one that does not scroll
                contentFlags |= ImGuiWindowFlags.NoScrollWithMouse;
            }
            long contentHeight = Math.max(height - (long) paddingTop - paddingBottom, 1);
            long contentWidth = Math.max(width - (long) paddingLeft - paddingRight, 1);
            ImGui.setCursorPos(posX + paddingLeft, posY + paddingTop);
            if (scrollDirection == ScrollDirection.HORIZONTAL) {
                // Dear ImGui cannot hide the scrollbar of one direction only. A content height that fits the window,
                // also above a horizontal scrollbar, leaves it no vertical scroll range, so it shows no vertical
                // scrollbar and clips the content below
                ImGui.setNextWindowContentSize(0f, Math.max(contentHeight - ImGui.getStyle().getScrollbarSize(), 1f));
            }
            float distanceX;
            float distanceY = 0f;
            if (scrollDirection == ScrollDirection.HORIZONTAL) {
                distanceX = wheelDistance(horizontalWheel + verticalWheel, WHEEL_STEP_LINES_X, contentWidth,
                        scrollSpeed);
            } else {
                // Dear ImGui does not count the scrollbar of the other direction as part of the window
                float scrollbarSize = ImGui.getStyle().getScrollbarSize();
                distanceX = wheelDistance(horizontalWheel, WHEEL_STEP_LINES_X,
                        verticalScrollTracker.scrolls(imGuiId) ? contentWidth - scrollbarSize : contentWidth,
                        scrollSpeed);
                distanceY = wheelDistance(verticalWheel, WHEEL_STEP_LINES_Y,
                        horizontalScrollTracker.scrolls(imGuiId) ? contentHeight - scrollbarSize : contentHeight,
                        scrollSpeed);
            }
            applyScroll(component, scrollsHorizontally, scrollsVertically, takesInput, imGuiId, frame, distanceX,
                    distanceY);
            ImGui.beginChild(id + "_content", contentWidth, contentHeight, false, contentFlags);
            if (!takesInput) {
                WindowScrollbars.release();
            }
            // Read immediately after that Begin, while the window that scrolls is current
            float horizontalRange = scrollsHorizontally ? ImGui.getScrollMaxX() : 0f;
            horizontalScrollTracker.update(component, imGuiId, frame, scrollsHorizontally ? ImGui.getScrollX() : 0f,
                    horizontalRange);
            float verticalRange = scrollsVertically ? ImGui.getScrollMaxY() : 0f;
            verticalScrollTracker.update(component, imGuiId, frame, scrollsVertically ? ImGui.getScrollY() : 0f,
                    verticalRange);
            if (component.getLayout() == Layout.NONE) {
                renderLayers(component, id, w, h, rendererProvider, bundleKeyResolver, takesInput);
            } else if (!component.getContent().isEmpty()) {
                Component first = component.getContent().getFirst().apply(w, h);
                rendererProvider.getRenderer(first).render(
                        first, w, h, rendererProvider, bundleKeyResolver, false, takesInput, ignoreMouseInput);
                float offsetX = ImGui.getItemRectSizeX();
                for (int i = 1; i < component.getContent().size(); ++i) {
                    if (component.getLayout() == Layout.HORIZONTAL) {
                        ImGui.sameLine(offsetX, 0);
                    }
                    Component c = component.getContent().get(i).apply(w, h);
                    rendererProvider.getRenderer(c).render(
                            c, w, h, rendererProvider, bundleKeyResolver, false, takesInput, ignoreMouseInput);
                    offsetX += ImGui.getItemRectSize().x;
                }
            }
            ImGui.endChild();
            boolean contentScrollsX = horizontalRange > 0;
            boolean contentScrollsY = verticalRange > 0;
            boolean takesVertical = takesWheel
                    && (scrollDirection == ScrollDirection.HORIZONTAL ? contentScrollsX : contentScrollsY);
            holdWheelRange(scalesWheel && contentScrollsX, takesVertical, originX, originY, width, height);
            ImGui.dummy(0f, 0f);
            if (component instanceof ModalPopup) {
                ImGui.endPopup();
            } else if (topLevel) {
                ImGui.end();
            } else {
                ImGui.endChild();
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        } finally {
            // The only pop of the popup's scope, also after a failure inside the popup
            if (popupScopePushed) {
                frameKeyboardFocus.popScope();
            }
            ImGui.popStyleVar();
            styleStack.popStyles(startDepth);
            grabsMouseWheel = enclosingGrabsMouseWheel;
        }
    }

    // Draws every component at the same position, each in a child window that sizes itself to the component. Dear
    // ImGui draws a window's own items below all of its child windows and gives the mouse to the child begun last,
    // so a component covers the ones before it only when each of them has a window of its own. A layer, which has the
    // size of its component, lets the mouse through exactly when that component does: a panel by its own setting, a
    // line always, any other component by the setting of this panel.
    private void renderLayers(Panel component, String id, int w, int h, RendererProvider rendererProvider,
                              BundleKeyResolver bundleKeyResolver, boolean enableInput) {
        boolean ignoreMouseInput = component.isIgnoreMouseInput();
        float posX = ImGui.getCursorPosX();
        float posY = ImGui.getCursorPosY();
        ImDrawList contentDrawList = ImGui.getWindowDrawList();
        for (int i = 0; i < component.getContent().size(); ++i) {
            Component c = component.getContent().get(i).apply(w, h);
            boolean layerIgnoresMouseInput = switch (c) {
                case Panel panel -> panel.isIgnoreMouseInput();
                case Line _ -> true;
                default -> ignoreMouseInput;
            };
            ImGui.setCursorPos(posX, posY);
            ImGui.beginChild(id + "_layer_" + i, 0, 0, CHILD_FLAGS_LAYER,
                    FLAGS_LAYER | WindowInputFlags.of(enableInput, layerIgnoresMouseInput));
            // A text's outline and shadow and the corners of a turned image reach out of its layer, up to the edge of
            // the panel's content
            boolean widensClipArea = c instanceof Text || c instanceof Image;
            ImDrawList layerDrawList = ImGui.getWindowDrawList();
            if (widensClipArea) {
                ImGui.pushClipRect(contentDrawList.getClipRectMinX(), contentDrawList.getClipRectMinY(),
                        contentDrawList.getClipRectMaxX(), contentDrawList.getClipRectMaxY(), false);
            }
            try {
                rendererProvider.getRenderer(c).render(
                        c, w, h, rendererProvider, bundleKeyResolver, false, enableInput, ignoreMouseInput);
            } finally {
                if (widensClipArea) {
                    // Not ImGui.popClipRect(), which would pop from a window that a failed renderer left open
                    layerDrawList.popClipRect();
                }
            }
            ImGui.endChild();
        }
    }

    // Called immediately after the Begin of an open top-level panel. Dear ImGui creates a NoBringToFrontOnFocus
    // window behind every other window and never raises it, so a panel found behind the top-level panel drawn before
    // it in the frame is moved directly above that panel. The earlier window is looked up by name on every call,
    // because after a new Dear ImGui context the remembered frame can be reached again with other windows.
    private void drawAbovePreviousTopLevelPanel(String name, int frame) {
        if (frame == topLevelFrame) {
            ImGuiWindow window = imgui.internal.ImGui.getCurrentWindow();
            ImGuiWindow previous = imgui.internal.ImGui.findWindowByName(previousTopLevelWindow);
            if (previous.isValidPtr() && isBehind(window, previous)) {
                // Directly behind the previous panel first, then the two neighbors swap places
                imgui.internal.ImGui.bringWindowToDisplayBehind(window, previous);
                imgui.internal.ImGui.bringWindowToDisplayBehind(previous, window);
            }
        }
        topLevelFrame = frame;
        previousTopLevelWindow = name;
    }

    private static boolean isBehind(ImGuiWindow window, ImGuiWindow other) {
        int index = imgui.internal.ImGui.findWindowDisplayIndex(window);
        return index < imgui.internal.ImGui.findWindowDisplayIndex(other);
    }

    // Called immediately before the Begin of the window that scrolls, with no other window begun in between. A
    // negative target leaves the offset of its direction as it is. A direction the panel does not scroll in is held
    // at 0, whatever else would move it, and its tracker is still asked, so that it judges and drops a request. The
    // distances are those of the wheel that the panel's own window took; a request that is applied overrides them.
    // Without input the offset of the frame before is held instead: in the first such frame Dear ImGui has already
    // scrolled the content window with a wheel motion, as the window still took input in the frame before
    private void applyScroll(Panel component, boolean scrollsHorizontally, boolean scrollsVertically,
                             boolean takesInput, int imGuiId, int frame, float wheelDistanceX, float wheelDistanceY) {
        float targetX = horizontalScrollTracker.scrollTarget(component, imGuiId, frame);
        float targetY = verticalScrollTracker.scrollTarget(component, imGuiId, frame);
        if (targetX < 0) {
            targetX = takesInput ? horizontalScrollTracker.wheelTarget(imGuiId, frame, wheelDistanceX)
                    : horizontalScrollTracker.heldTarget(imGuiId, frame);
        }
        if (targetY < 0) {
            targetY = takesInput ? verticalScrollTracker.wheelTarget(imGuiId, frame, wheelDistanceY)
                    : verticalScrollTracker.heldTarget(imGuiId, frame);
        }
        if (!scrollsHorizontally) {
            targetX = 0f;
        }
        if (!scrollsVertically) {
            targetY = 0f;
        }
        if (targetX >= 0 || targetY >= 0) {
            ImGui.setNextWindowScroll(targetX, targetY);
        }
    }

    // Called immediately after the Begin of the window of a panel that takes the wheel, like takeVerticalWheel. With
    // Shift held, Dear ImGui scrolls sideways with the vertical wheel
    private static float takeHorizontalWheel() {
        ImGuiIO io = ImGui.getIO();
        float wheel = io.getMouseWheelRequestAxisSwap() ? io.getMouseWheel() : io.getMouseWheelH();
        return takeWheel(wheel, ImGui.getScrollX(), ImGui.getScrollMaxX());
    }

    private static float takeVerticalWheel() {
        return takeWheel(ImGui.getIO().getMouseWheel(), ImGui.getScrollY(), ImGui.getScrollMaxY());
    }

    // Dear ImGui chooses the window that the wheel scrolls, so an offset away from the rest offset, on the side the
    // wheel turned to, means that it chose this window. Returns that wheel motion, or 0 when the wheel did not scroll
    // this window
    private static float takeWheel(float wheel, float offset, float range) {
        boolean movedByWheel = offset < WHEEL_REST ? wheel > 0 : offset > WHEEL_REST && wheel < 0;
        return movedByWheel && range >= 2 * WHEEL_REST ? wheel : 0f;
    }

    // Called as the last item of the window of every panel, so that one that no longer takes the wheel returns to an
    // offset of 0. A dummy beyond the panel's edges gives
    // the window a scroll range in each direction whose wheel it takes, which makes it the window that Dear ImGui
    // scrolls with that wheel; in a direction without a range the wheel goes to a window that contains the panel. The
    // offsets set here apply when the window is next begun
    private static void holdWheelRange(boolean takesHorizontal, boolean takesVertical, float x, float y, int width,
                                       int height) {
        float restX = takesHorizontal ? WHEEL_REST : 0f;
        float restY = takesVertical ? WHEEL_REST : 0f;
        if (takesHorizontal || takesVertical) {
            ImGui.setCursorPos(takesHorizontal ? x + width + 2 * WHEEL_REST - 1 : x,
                    takesVertical ? y + height + 2 * WHEEL_REST - 1 : y);
            ImGui.dummy(1, 1);
        }
        if (ImGui.getScrollX() != restX) {
            ImGui.setScrollX(restX);
        }
        if (ImGui.getScrollY() != restY) {
            ImGui.setScrollY(restY);
        }
    }

    // The distance that the given wheel motion scrolls a content window of the given size in the scrolled direction:
    // the step that Dear ImGui scrolls a window with the wheel, times the panel's scroll speed
    private static float wheelDistance(float wheel, float stepLines, float windowSize, float scrollSpeed) {
        float step = (float) Math.floor(
                Math.min(stepLines * ImGui.getFontSize(), WHEEL_STEP_MAX_RATIO * Math.max(windowSize, 0f)));
        return -wheel * step * scrollSpeed;
    }

    private static int scrollFlags(ScrollDirection scrollDirection) {
        return switch (scrollDirection) {
            case NONE -> ImGuiWindowFlags.NoScrollbar | ImGuiWindowFlags.NoScrollWithMouse;
            case VERTICAL -> 0;
            case HORIZONTAL, BOTH -> ImGuiWindowFlags.HorizontalScrollbar;
        };
    }

    private static boolean scrollsHorizontally(ScrollDirection scrollDirection) {
        return scrollDirection == ScrollDirection.HORIZONTAL || scrollDirection == ScrollDirection.BOTH;
    }

    private static boolean scrollsVertically(ScrollDirection scrollDirection) {
        return scrollDirection == ScrollDirection.VERTICAL || scrollDirection == ScrollDirection.BOTH;
    }

    private static class StyleStack {
        private final ArrayStack<StyleApplier<?>> styleAppliers = new ArrayStack<>();
        private final ArrayStack<StyleApplier.Styles> styles = new ArrayStack<>();

        @SuppressWarnings({"rawtypes", "unchecked"})
        private void pushStyle(Style style, RendererProvider rendererProvider) {
            StyleApplier applier = rendererProvider.getStyleApplier(style);
            StyleApplier.Styles styles = applier.applyStyles(style, rendererProvider);

            styleAppliers.push(applier);
            this.styles.push(styles);
        }

        private void popStyles(int startDepth) {
            while (styleAppliers.size() > startDepth) {
                styleAppliers.pop().popStyles(styles.pop());
            }
        }

        private int depth() {
            return styleAppliers.size();
        }
    }

    private static class ArrayStack<ElementType> {
        private static final int INITIAL_SIZE = 256;
        private Object[] data = new Object[INITIAL_SIZE];
        private int size = 0;

        public void push(ElementType object) {
            Object[] data = this.data;
            if (size == data.length) {
                Object[] newData = new Object[data.length << 1];
                System.arraycopy(data, 0, newData, 0, size);
                data = newData;
            }
            this.data = data;
            data[size++] = object;
        }

        @SuppressWarnings("unchecked")
        public ElementType pop() {
            if (size == 0) {
                throw new NoSuchElementException();
            }
            ElementType element = (ElementType) data[--size];
            data[size] = null;
            return element;
        }

        public int size() {
            return size;
        }
    }
}
