package com.ivan1pl.lorisui.imgui.renderer.impl;

// What one draw of an input field means for its component: edited is the text to pass to the edit action, because the
// user changed what the input shows, and committed is the text to commit; each is null when there is none
record InputEdit(String edited, String committed) {}
