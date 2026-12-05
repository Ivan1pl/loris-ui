package com.ivan1pl.lorisui.imgui.impl;

import com.ivan1pl.lorisui.imgui.backend.ImGuiBackend;

import java.util.Objects;
import java.util.function.Function;

public final class BackendAccess {
    // Registered once by ImGuiBackend's static initializer, so the renderer reaches a backend's private state without
    // public API
    private static Function<ImGuiBackend, PendingNavigationActions> pendingNavigationActionsLookup;

    private BackendAccess() {}

    public static void register(Function<ImGuiBackend, PendingNavigationActions> lookup) {
        Objects.requireNonNull(lookup, "lookup");
        if (pendingNavigationActionsLookup != null) {
            throw new IllegalStateException("Backend access is already registered");
        }
        pendingNavigationActionsLookup = lookup;
    }

    public static PendingNavigationActions pendingNavigationActions(ImGuiBackend backend) {
        return pendingNavigationActionsLookup.apply(backend);
    }
}
