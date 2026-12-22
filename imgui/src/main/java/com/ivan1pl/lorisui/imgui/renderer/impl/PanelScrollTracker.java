package com.ivan1pl.lorisui.imgui.renderer.impl;

import com.ivan1pl.lorisui.api.component.Panel;

import java.util.HashMap;
import java.util.Map;

// Tracks the scroll position of panels in one direction; a renderer keeps one tracker per direction. The window of a
// tabbed panel, which has no scroll requests and reports no position, uses only the methods without a panel
final class PanelScrollTracker {
    // Dear ImGui rounds an applied scroll offset to whole pixels (0.5 px), plus 0.01 px for float error
    private static final float TOLERANCE = 0.51f;
    private static final float NO_TARGET = -1f;

    private final Axis axis;
    private final Map<Integer, Entry> entries = new HashMap<>();
    private int currentFrame = 0;
    // The judgment of the draw in progress, made by scrollTarget and discarded by update or on any frame change, so
    // it always belongs to the current frame
    private boolean judged;
    private int judgedId;
    private long judgedStamp;
    private float judgedRequest;
    private float judgedTarget;
    // The offset asked for by wheelTarget, consumed by the update that follows it
    private float wheelTarget = NO_TARGET;

    PanelScrollTracker(Axis axis) {
        this.axis = axis;
    }

    // Called before the Begin of the window that scrolls; a negative result means no scroll is applied. A target is
    // returned only when the ID was drawn in each of the two frames before, so the range cached by the later of them
    // was computed from content drawn in the frame before it
    float scrollTarget(Panel panel, int id, int frame) {
        advanceTo(frame);
        if (!axis.requests(panel)) {
            judged = false;
            return NO_TARGET;
        }

        judged = true;
        judgedId = id;
        judgedStamp = axis.requestTime(panel);
        judgedRequest = axis.requestedPosition(panel);
        judgedTarget = NO_TARGET;
        Entry entry = entries.get(id);
        if (entry != null && entry.frame == frame - 1 && entry.rangeKnown && entry.range > 0) {
            judgedTarget = judgedRequest * entry.range;
        }
        return judgedTarget;
    }

    // Called after scrollTarget and before the same Begin, with the distance that the mouse wheel scrolls the window in
    // this frame; a negative result means no scroll is applied. Dear ImGui scrolls by whole pixels, so the part of
    // the distance it rounded off before is added, or a slow panel would never move with small wheel motions
    float wheelTarget(int id, int frame, float distance) {
        wheelTarget = NO_TARGET;
        Entry entry = entries.get(id);
        if (distance != 0 && entry != null && entry.frame == frame - 1) {
            wheelTarget = Math.clamp(entry.offset + entry.remainder + distance, 0f, entry.range);
        }
        return wheelTarget;
    }

    // Called before the Begin of a window without input, with the offset the window had in the frame before, at which
    // it is to stay; a negative result means it was not drawn in that frame, or was already drawn in this one
    float heldTarget(int id, int frame) {
        Entry entry = entries.get(id);
        return entry != null && entry.frame == frame - 1 ? entry.offset : NO_TARGET;
    }

    // Whether the content overflowed in this direction at the last draw of the ID
    boolean scrolls(int id) {
        Entry entry = entries.get(id);
        return entry != null && entry.range > 0;
    }

    // Called after that Begin, with the window's scroll offset and range in this direction, or with a range of 0 when
    // the panel does not scroll in it, which drops a request like content that fits. Only the first draw of an ID in a
    // frame is recorded, so a further draw in the same frame only reports its position. The clear checks run against
    // the entry as recorded by the draw before this one
    void update(Panel panel, int id, int frame, float offset, float range) {
        advanceTo(frame);
        axis.report(panel, range > 0 ? Math.clamp(offset / range, 0f, 1f) : 0f);

        boolean judgedHere = judged && judgedId == id;
        if (judgedHere && (isReached(entries.get(id), frame, offset, range) || isUserDrag(offset, range))) {
            clearJudgedRequest(panel);
        }
        record(id, frame, offset, range, judgedHere);
    }

    // The update of a window that is not a panel's
    void update(int id, int frame, float offset, float range) {
        advanceTo(frame);
        record(id, frame, offset, range, false);
    }

    private void record(int id, int frame, float offset, float range, boolean judgedHere) {
        Entry entry = entries.get(id);
        if (entry == null) {
            entry = new Entry();
            entries.put(id, entry);
            entry.record(frame, offset, range, false, judgedHere, judgedStamp);
        } else if (entry.frame != frame) {
            entry.updateRemainder(offset, wheelTarget);
            entry.record(frame, offset, range, entry.frame == frame - 1, judgedHere, judgedStamp);
        }
        judged = false;
        wheelTarget = NO_TARGET;
    }

    // Judged only when the same request was already pending at the draw in the previous frame, as the range read after
    // Begin includes content drawn after the request only from then on
    private boolean isReached(Entry entry, int frame, float offset, float range) {
        return entry != null && entry.frame == frame - 1 && entry.requestSeen && entry.requestStamp == judgedStamp
                && Math.abs(offset - judgedRequest * range) <= TOLERANCE;
    }

    // Only the scrollbar moves the offset inside Begin after the applied target, which Begin clamps to the range
    private boolean isUserDrag(float offset, float range) {
        return judgedTarget >= 0 && Math.abs(offset - Math.min(judgedTarget, range)) > TOLERANCE;
    }

    // A request renewed since scrollTarget has a new stamp and stays pending; a renewal between the two reads below is
    // the accepted race, as Panel has no conditional clear
    private void clearJudgedRequest(Panel panel) {
        if (axis.requests(panel) && axis.requestTime(panel) == judgedStamp) {
            axis.clearRequest(panel);
        }
    }

    // A skipped frame, or a lower frame when a new Dear ImGui context restarts the count, drops every entry
    private void advanceTo(int frame) {
        if (frame == currentFrame) {
            return;
        }
        int endedFrame = currentFrame;
        if (frame == endedFrame + 1) {
            entries.values().removeIf(entry -> entry.frame != endedFrame);
        } else {
            entries.clear();
        }
        judged = false;
        wheelTarget = NO_TARGET;
        currentFrame = frame;
    }

    // The scroll position members of a panel for one direction
    enum Axis {
        VERTICAL {
            @Override
            boolean requests(Panel panel) {
                return panel.requestsVerticalScrollPosition();
            }

            @Override
            long requestTime(Panel panel) {
                return panel.getVerticalScrollPositionRequestTime();
            }

            @Override
            float requestedPosition(Panel panel) {
                return panel.getRequestedVerticalScrollPosition();
            }

            @Override
            void clearRequest(Panel panel) {
                panel.clearVerticalScrollPositionRequest();
            }

            @Override
            void report(Panel panel, float position) {
                panel.reportVerticalScrollPosition(position);
            }
        },
        HORIZONTAL {
            @Override
            boolean requests(Panel panel) {
                return panel.requestsHorizontalScrollPosition();
            }

            @Override
            long requestTime(Panel panel) {
                return panel.getHorizontalScrollPositionRequestTime();
            }

            @Override
            float requestedPosition(Panel panel) {
                return panel.getRequestedHorizontalScrollPosition();
            }

            @Override
            void clearRequest(Panel panel) {
                panel.clearHorizontalScrollPositionRequest();
            }

            @Override
            void report(Panel panel, float position) {
                panel.reportHorizontalScrollPosition(position);
            }
        };

        abstract boolean requests(Panel panel);
        abstract long requestTime(Panel panel);
        abstract float requestedPosition(Panel panel);
        abstract void clearRequest(Panel panel);
        abstract void report(Panel panel, float position);
    }

    private static final class Entry {
        private int frame;
        private float offset;
        // The part of the wheel's scroll distance that rounding the offset to whole pixels left out
        private float remainder;
        private float range;
        private boolean rangeKnown;
        private boolean requestSeen;
        private long requestStamp;

        // Kept while the wheel rests, and dropped when anything else than the wheel moved the window
        private void updateRemainder(float offset, float wheelTarget) {
            if (wheelTarget >= 0) {
                float difference = wheelTarget - offset;
                remainder = Math.abs(difference) <= TOLERANCE ? difference : 0f;
            } else if (offset != this.offset) {
                remainder = 0f;
            }
        }

        private void record(int frame, float offset, float range, boolean rangeKnown, boolean requestSeen,
                            long requestStamp) {
            this.frame = frame;
            this.offset = offset;
            this.range = range;
            this.rangeKnown = rangeKnown;
            this.requestSeen = requestSeen;
            this.requestStamp = requestStamp;
        }
    }
}
