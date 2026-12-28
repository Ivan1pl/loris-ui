# Changelog

## 1.1.0

- Added lines and arrows
- Added rotation, tint, offset, and masking to images
- Added dynamic mask colors to masked image backgrounds
- Added underline, outline, and shadow to text
- Added change callbacks to text and number inputs
- Added opacity to panels, buttons, and popups
- Added horizontal scrolling and scroll speed to panels
- Added sizes that follow the window size to `TabbedPanel`
- Improved image masking performance
- Changed the mouse wheel over overflowing text to always scroll the panel around it
- Changed fonts with custom glyph ranges to always include Basic Latin and Latin-1 Supplement
- Changed texture drawing to reject non-positive texture sizes in every image mode
- Fixed a rare crash when font data moved in memory
- Deprecated `scrollable`, `isScrollable`, and the scroll position methods of `Panel` that name no direction
- Breaking: `TabbedPanel.getWidth` and `getHeight` now take the window size
- Breaking: custom `RendererProvider` implementations must add `renderTexture` with rotation and tint
