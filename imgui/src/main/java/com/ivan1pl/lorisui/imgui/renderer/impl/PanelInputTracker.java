package com.ivan1pl.lorisui.imgui.renderer.impl;

import com.ivan1pl.lorisui.api.component.Button;
import com.ivan1pl.lorisui.api.component.Panel;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Queue;

final class PanelInputTracker {
    private final Map<Integer, HoveredPanel> hoveredPanels = new HashMap<>();
    // Hovers of panels not drawn in the frame that ended; each is removed before its hover action runs, so a throwing
    // action leaves the rest to the next update
    private final Queue<Panel> endedHovers = new ArrayDeque<>();
    private int currentFrame = 0;
    private int pressedId;
    private boolean pressRecorded;
    private boolean pressProcessedThisFrame;
    private boolean releaseSeenThisFrame;

    void update(Panel panel, int id, int frame, boolean hovered) {
        startUpdate(frame);
        updateHover(panel, id, frame, hovered);
    }

    // A held press and the keyboard focus look keep a button hovered. All state is updated before the hover action
    // runs, then the click, so an exception thrown by the hover action skips only the click
    boolean update(Button button, int id, int frame, boolean hovered, boolean mouseClicked, boolean mouseDown,
                   boolean mouseReleased, boolean keyboardFocused, boolean keyActivated) {
        startUpdate(frame);

        if (mouseClicked) {
            if (!pressProcessedThisFrame) {
                pressRecorded = false;
                pressProcessedThisFrame = true;
            }
            if (hovered) {
                pressedId = id;
                pressRecorded = true;
            }
        }

        boolean pressedHere = pressRecorded && pressedId == id;
        boolean held = mouseDown && pressedHere;

        boolean clickDue = false;
        if (mouseReleased) {
            releaseSeenThisFrame = true;
            if (hovered && pressedHere) {
                clickDue = true;
                pressRecorded = false;
            }
        }

        updateHover(button, id, frame, hovered || held || keyboardFocused);
        if (clickDue || keyActivated) {
            button.click();
        }
        return hovered && held;
    }

    private void startUpdate(int frame) {
        if (frame != currentFrame) {
            startFrame(frame);
        }
        while (!endedHovers.isEmpty()) {
            endedHovers.remove().hover(false);
        }
    }

    private void updateHover(Panel panel, int id, int frame, boolean hovered) {
        if (hovered) {
            if (hoveredPanels.put(id, new HoveredPanel(panel, frame)) == null) {
                panel.hover(true);
            }
        } else {
            HoveredPanel ended = hoveredPanels.remove(id);
            if (ended != null) {
                ended.panel().hover(false);
            }
        }
    }

    private void startFrame(int frame) {
        int endedFrame = currentFrame;
        boolean consecutive = frame == endedFrame + 1;
        if (!consecutive || releaseSeenThisFrame) {
            pressRecorded = false;
        }
        Iterator<HoveredPanel> iterator = hoveredPanels.values().iterator();
        while (iterator.hasNext()) {
            HoveredPanel hoveredPanel = iterator.next();
            if (!consecutive || hoveredPanel.frame() != endedFrame) {
                endedHovers.add(hoveredPanel.panel());
                iterator.remove();
            }
        }
        pressProcessedThisFrame = false;
        releaseSeenThisFrame = false;
        currentFrame = frame;
    }

    // The most recently drawn instance of a hovered panel and the frame it was drawn in
    private record HoveredPanel(Panel panel, int frame) {}
}
