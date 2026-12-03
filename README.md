# LorisUI

LorisUI is a declarative Java UI library for in-game menus, HUDs and tool screens. You describe a screen as a tree of plain components (panels, buttons, text, inputs, images, popups, pixel canvases) built with fluent builders, and a pluggable backend draws it. Game code depends only on a small toolkit-agnostic API, not on the UI toolkit, the render loop or the engine.

The included backend draws with [Dear ImGui](https://github.com/ocornut/imgui) on OpenGL 3, OpenGL ES 3, SDL_GPU or Vulkan 1.3. It can be hosted in [jMonkeyEngine 3](https://jmonkeyengine.org/) or in an application's own [LWJGL](https://www.lwjgl.org/) window and loop (SDL3 or GLFW).

LorisUI is at version `1.0-SNAPSHOT` and is not published to a public Maven repository yet; to use it, build it locally as described below.

## Modules

| Directory | Artifact | What it is |
|-----------|----------|------------|
| `api` | `loris-ui-api` | The toolkit-agnostic API: components, styles, screens and their lifecycle, and the `Backend` interface that draws them. It has no dependencies outside the JDK. |
| `imgui` | `loris-ui-imgui` | The Dear ImGui backend, which draws the API's components on OpenGL 3, OpenGL ES 3, SDL_GPU or Vulkan. |
| `imgui-gles3` | `loris-ui-imgui-gles3` | Internal OpenGL ES 3 renderer for Dear ImGui, used by `loris-ui-imgui`. Not meant to be used directly. |
| `imgui-vulkan` | `loris-ui-imgui-vulkan` | Internal Vulkan renderer for Dear ImGui, used by `loris-ui-imgui`. Not meant to be used directly. |
| `jme3` | `loris-ui-jme3` | The host for jMonkeyEngine 3 applications, on jME's default ANGLE renderer or on OpenGL. |
| `lwjgl` | `loris-ui-lwjgl` | The host for applications with their own LWJGL window and loop: SDL3 with OpenGL 3, SDL_GPU or Vulkan, or GLFW with OpenGL 3. |
| `examples` | not published | Six runnable demos, one per host and graphics API. |
| `javadocs` | not published | Builds one site with the Javadoc of all the libraries. |

Dependencies point only toward `loris-ui-api`:

```
loris-ui-jme3  ──┐
                 ├──▶ loris-ui-imgui ──▶ loris-ui-api
loris-ui-lwjgl ──┘
```

An application depends on one host module, `loris-ui-jme3` or `loris-ui-lwjgl`, which brings the backend (with its two internal renderer modules) and the API with it.

## Building Locally

You need:

- **JDK 25**, installed where Gradle can find it. Gradle itself may run on another JDK, but it compiles and tests with JDK 25 and does not download one.
- **Network access** for the first build, which downloads Gradle, the dependencies and Checkstyle.

Gradle comes with the repository (the `gradlew` wrapper), so nothing else has to be installed. On Windows use `gradlew.bat` instead of `./gradlew`.

Build everything:

```
./gradlew build
```

This compiles all modules and runs the unit tests, Checkstyle and the Javadoc check. Any Checkstyle violation or Javadoc warning fails the build. The tests need no window and no GPU.

Install the libraries into your local Maven repository (`~/.m2/repository`):

```
./gradlew publishToMavenLocal
```

Another project on the same machine can then use them:

```groovy
repositories {
    mavenLocal()
    mavenCentral()
}

dependencies {
    implementation 'com.ivan1pl.loris-ui:loris-ui-jme3:1.0-SNAPSHOT'   // or loris-ui-lwjgl
}
```

Build the Javadoc site, then open `javadocs/build/javadocs/index.html`:

```
./gradlew :javadocs:aggregateJavadocs
```

### Running the Examples

Each example opens a window with the same demo screens:

| Command | Host and graphics API |
|---------|-----------------------|
| `./gradlew runJme3Example` | jMonkeyEngine, OpenGL ES 3 (jME's default ANGLE renderer) |
| `./gradlew runJme3Gl3Example` | jMonkeyEngine, OpenGL 3 |
| `./gradlew runLwjglSdlGl3Example` | LWJGL, SDL3 with OpenGL 3 |
| `./gradlew runLwjglGlfwGl3Example` | LWJGL, GLFW with OpenGL 3 |
| `./gradlew runLwjglSdlGpuExample` | LWJGL, SDL3 with SDL_GPU |
| `./gradlew runLwjglSdlVulkanExample` | LWJGL, SDL3 with Vulkan (needs a Vulkan 1.3 driver) |

`./gradlew runAllExamples` starts all six at once.

## License

LorisUI is licensed under the [Apache License 2.0](LICENSE). The two internal renderer modules contain code ported from Dear ImGui and imgui-java and are licensed under the MIT License instead: see [`imgui-gles3/LICENSE`](imgui-gles3/LICENSE) and [`imgui-vulkan/LICENSE`](imgui-vulkan/LICENSE).
