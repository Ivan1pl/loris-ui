package com.ivan1pl.lorisui.imgui;

import imgui.sdl3.ImGuiImplSdl3;
import org.lwjgl.sdl.SDLEvents;
import org.lwjgl.sdl.SDLVideo;
import org.lwjgl.sdl.SDL_Event;
import org.lwjgl.sdl.SDL_MouseMotionEvent;
import org.lwjgl.sdl.SDL_WindowEvent;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

final class SdlMouseEvents {
    private SdlMouseEvents() {}

    // Passes an event of the window to Dear ImGui's SDL3 backend. Motion events are its only source of mouse
    // positions, so a motion of this window reaches it as a copy with the position in UI pixels; the application's
    // event is left unchanged
    static void forward(ImGuiRenderer renderer, ImGuiImplSdl3 implSdl3, long eventPtr) {
        DisplayScaling scaling = renderer.getDisplayScaling();
        int type = SDL_Event.ntype(eventPtr);
        if (type == SDLEvents.SDL_EVENT_MOUSE_MOTION) {
            long motion = eventPtr + SDL_Event.MOTION;
            if (isOwnWindow(renderer, SDL_MouseMotionEvent.nwindowID(motion))) {
                float x = SDL_MouseMotionEvent.nx(motion);
                float y = SDL_MouseMotionEvent.ny(motion);
                scaling.trackMouse(x, y);
                if (scaling.isScaled()) {
                    forwardScaledMotion(implSdl3, eventPtr, scaling.toUiX(x), scaling.toUiY(y));
                    return;
                }
            }
        } else if (type == SDLEvents.SDL_EVENT_WINDOW_MOUSE_LEAVE
                && isOwnWindow(renderer, SDL_WindowEvent.nwindowID(eventPtr + SDL_Event.WINDOW))) {
            scaling.forgetMouse();
        }
        implSdl3.processEvent(eventPtr);
    }

    private static void forwardScaledMotion(ImGuiImplSdl3 implSdl3, long eventPtr, float uiX, float uiY) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            SDL_Event scaled = SDL_Event.malloc(stack);
            MemoryUtil.memCopy(eventPtr, scaled.address(), SDL_Event.SIZEOF);
            long motion = scaled.address() + SDL_Event.MOTION;
            SDL_MouseMotionEvent.nx(motion, uiX);
            SDL_MouseMotionEvent.ny(motion, uiY);
            implSdl3.processEvent(scaled.address());
        }
    }

    private static boolean isOwnWindow(ImGuiRenderer renderer, int windowId) {
        return windowId == SDLVideo.SDL_GetWindowID(renderer.getWindowHandle());
    }
}
