package com.ivan1pl.lorisui.imgui.renderer.impl;

// What one draw of an input field reported: editing means the input was Dear ImGui's active item at any point during
// its widget call, and cancelled means a forwarded cancel released it while it was active
record InputTextResult(boolean edited, boolean submitted, boolean editing, boolean cancelled) {}
