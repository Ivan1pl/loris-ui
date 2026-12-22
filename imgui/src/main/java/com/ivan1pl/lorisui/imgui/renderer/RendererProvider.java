package com.ivan1pl.lorisui.imgui.renderer;

import com.ivan1pl.lorisui.api.component.Canvas;
import com.ivan1pl.lorisui.api.component.Component;
import com.ivan1pl.lorisui.api.component.ImageMode;
import com.ivan1pl.lorisui.api.component.style.Style;
import com.ivan1pl.lorisui.api.core.Color;
import com.ivan1pl.lorisui.imgui.backend.TextureData;
import com.ivan1pl.lorisui.imgui.renderer.style.StyleApplier;

import java.io.IOException;

/**
 * Finds the renderer for a component and the style applier for a style, and loads and draws textures.
 *
 * <p>{@link com.ivan1pl.lorisui.imgui.backend.ImGuiBackend ImGuiBackend} implements this interface and passes itself to
 * every {@link Renderer}, which uses it to draw child components, apply styles and draw images.
 */
public interface RendererProvider {
    /**
     * Returns the renderer for the given component.
     *
     * @param component       component to draw; must not be null
     * @param <ComponentType> type of the component
     * @return the renderer for the component, never {@code null}
     * @throws IllegalStateException if there is no renderer for the component
     */
    <ComponentType extends Component> Renderer<? super ComponentType> getRenderer(ComponentType component);

    /**
     * Returns the style applier for the given style.
     *
     * @param style       style to apply; must not be null
     * @param <StyleType> type of the style
     * @return the style applier for the style, never {@code null}
     * @throws IllegalStateException if there is no style applier for the style
     */
    <StyleType extends Style> StyleApplier<? super StyleType> getStyleApplier(StyleType style);

    /**
     * Returns the texture for the given image resource, loading it only when it is not loaded yet. Equal paths, with
     * or without the leading {@code /}, return the same texture until the backend's textures are unloaded. A failed
     * load is not remembered, so the next request tries again.
     *
     * <p>{@code resourcePath} is a class-path resource name, where a leading {@code /} is optional. On the module path
     * the resource must be outside any Java package of a named module, or in a package that the application module
     * opens unconditionally ({@code opens pkg;}). A qualified {@code opens pkg to ...} is not enough.
     *
     * <p>Must be called on the host's UI thread with the window's graphics context ready, typically from
     * {@link Renderer#render}.
     *
     * @param resourcePath class-path resource name of the image; must not be null
     * @return the texture, never {@code null}
     * @throws NullPointerException if {@code resourcePath} is null
     * @throws IOException          if the texture is not loaded yet and the resource does not exist, cannot be read or
     *                              cannot be decoded as an image
     */
    TextureData loadTexture(String resourcePath) throws IOException;

    /**
     * Returns the texture for the given image resource recolored with the given channel masks, loading it only when
     * it is not loaded yet. Equal paths, with or without the leading {@code /}, and equal masks (compared with
     * {@link Color#equals}) return the same texture while it is requested in every frame. The backend may release a
     * texture that was not requested in the previous frame and load it again later, so request the texture in every
     * frame that draws it. Every new combination of masks loads the image again, which is slow for large images whose
     * masks change in every frame. A {@code null} mask differs from any non-null mask. A failed load is not remembered,
     * so the next request tries again.
     *
     * <p>When any mask is non-null, every pixel is recolored with {@link Color#mask(Color, Color, Color)
     * Color.mask(maskedR, maskedG, maskedB)}; when all masks are {@code null}, the image is loaded unchanged.
     *
     * <p>{@code resourcePath} is a class-path resource name, where a leading {@code /} is optional. On the module path
     * the resource must be outside any Java package of a named module, or in a package that the application module
     * opens unconditionally ({@code opens pkg;}). A qualified {@code opens pkg to ...} is not enough.
     *
     * <p>Must be called on the host's UI thread with the window's graphics context ready, typically from
     * {@link Renderer#render}.
     *
     * @param resourcePath class-path resource name of the image; must not be null
     * @param maskedR      color replacing the red channel, or {@code null} to keep it
     * @param maskedG      color replacing the green channel, or {@code null} to keep it
     * @param maskedB      color replacing the blue channel, or {@code null} to keep it
     * @return the texture, never {@code null}
     * @throws NullPointerException if {@code resourcePath} is null
     * @throws IOException          if the texture is not loaded yet and the resource does not exist, cannot be read or
     *                              cannot be decoded as an image
     */
    TextureData loadTexture(String resourcePath, Color maskedR, Color maskedG, Color maskedB) throws IOException;

    /**
     * Returns the texture that shows the given canvas's image, bringing it up to date with the canvas's pixels. On the
     * first call for a canvas, and after the texture was released, the texture is created from the whole image;
     * otherwise only the pixels changed since the previous call are uploaded, and the same texture is returned. The
     * texture is as large as the canvas's resolution.
     *
     * <p>Each backend keeps its own texture per canvas. It releases the texture when its textures are unloaded, and
     * when the canvas was not drawn while the previous frame was drawn; a canvas drawn again later gets a new texture.
     * A canvas must therefore be drawn by one backend only, because the pixel changes this method uploads are not
     * uploaded again for another backend.
     *
     * <p>A failed call leaves the backend able to retry: the next call creates the texture again, or uploads the whole
     * image to the existing texture. The OpenGL and OpenGL ES backends do not detect a texture that cannot be created
     * or updated, for example one too large for the hardware; the canvas may then be drawn blank instead.
     *
     * <p>Must be called on the host's UI thread with the window's graphics context ready, typically from
     * {@link Renderer#render}. Component callbacks that change the canvas should run before this call, so that their
     * changes are shown in the same frame.
     *
     * @param canvas canvas whose image the texture shows; must not be null
     * @return the texture, never {@code null}
     * @throws NullPointerException  if {@code canvas} is null
     * @throws IllegalStateException if the graphics API reports a failure to create or update the texture
     * @throws RuntimeException      if the texture cannot be created or updated for another reason
     */
    TextureData loadTexture(Canvas canvas);

    /**
     * Draws a texture as an upright image in its own colors, as described for
     * {@link #renderTexture(long, ImageMode, int, int, int, int, float, Color)}.
     *
     * @param id            texture ID, as returned in {@link TextureData#id()}
     * @param imageMode     how the texture is mapped onto the image; must not be null
     * @param width         width of the drawn image in pixels
     * @param height        height of the drawn image in pixels
     * @param textureWidth  full width of the texture in pixels; must be positive
     * @param textureHeight full height of the texture in pixels; must be positive
     * @throws IllegalArgumentException if {@code textureWidth} or {@code textureHeight} is {@code 0} or less; nothing
     *                                  is drawn then
     */
    default void renderTexture(long id, ImageMode imageMode, int width, int height, int textureWidth,
                               int textureHeight) {
        renderTexture(id, imageMode, width, height, textureWidth, textureHeight, 0f, null);
    }

    /**
     * Draws a texture as a {@code width} by {@code height} pixel image at the current Dear ImGui cursor position, using
     * the given image mode to choose which part of the texture is shown and how it is scaled, turned around the center
     * of the image and multiplied by a tint color. An {@link ImageMode.Repeat} image is drawn as a grid of texture
     * tiles at their native size, cut at the right and bottom edges, so it looks the same with every graphics API. The
     * cost grows with the number of tiles; prefer textures that are not much smaller than the area they cover. Must be
     * called on the host's UI thread, from a renderer while it draws.
     *
     * <p>The image is one Dear ImGui item of {@code width} by {@code height} pixels, whatever the rotation. The corners
     * of a turned image reach out of that area. They are cut off at the clip area of the current window's draw list,
     * so a renderer that shows them outside its window pushes a larger clip area on that draw list first.
     *
     * @param id            texture ID, as returned in {@link TextureData#id()}
     * @param imageMode     how the texture is mapped onto the image; must not be null
     * @param width         width of the drawn image in pixels, before it is turned
     * @param height        height of the drawn image in pixels, before it is turned
     * @param textureWidth  full width of the texture in pixels; must be positive
     * @param textureHeight full height of the texture in pixels; must be positive
     * @param rotation      angle in degrees by which the image is turned, positive clockwise; must be finite
     * @param tint          color that the image's colors are multiplied by, whose alpha fades the image, or
     *                      {@code null} for no tint
     * @throws IllegalArgumentException if {@code rotation} is not finite, or else if {@code textureWidth} or
     *                                  {@code textureHeight} is {@code 0} or less; nothing is drawn then
     */
    void renderTexture(long id, ImageMode imageMode, int width, int height, int textureWidth, int textureHeight,
                       float rotation, Color tint);
}
