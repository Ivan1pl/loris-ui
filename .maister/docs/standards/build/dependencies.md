# Gradle Dependencies

### Shared Versions in Root `ext`
Versions used by more than one module or declaration (jMonkeyEngine, LWJGL, Mockito, imgui-java, Checkstyle) are defined once in the root `ext` block, at the top of the root `build.gradle`, after the `plugins` block and before `allprojects`. Add new shared versions there instead of hardcoding them in subprojects.

Subprojects reference them explicitly as `rootProject.ext.<name>` inside double-quoted coordinates. The implicit form (`$jmonkeyVersion`, resolved through the parent project) is deprecated in Gradle 9.6 and fails in Gradle 10.

```groovy
implementation "org.jmonkeyengine:jme3-core:${rootProject.ext.jmonkeyVersion}"
testImplementation "org.mockito:mockito-core:${rootProject.ext.mockitoVersion}"
```

Mockito is a test dependency of `api` only (see `testing/test-writing.md`); other modules don't declare it until a test uses it.

### Dependency Scopes for Toolkit Libraries
- A library module declares a dependency as `api` only when its types appear in the module's exported signatures (`api project(':loris-ui-api')` in `imgui`).
- Toolkit libraries used only inside the implementation are never `api`: compile against a pinned version with `compileOnly`, and declare the runtime requirement with `runtimeOnly` and a rich-version range that prefers the tested version, so consumers get the toolkit at runtime but not on their compile classpath.
- A toolkit library the module calls directly but never exposes is `implementation` (e.g. `lwjgl-stb` in `imgui`), and so is an internal helper subproject whose types never appear in exported signatures.

```groovy
compileOnly "io.github.spair:imgui-java-app:${rootProject.ext.imguiVersion}"

runtimeOnly('io.github.spair:imgui-java-app') {
    version {
        require "[${rootProject.ext.imguiVersion},1.93)"
        prefer rootProject.ext.imguiVersion
    }
}
```

Cap toolkit ranges below the next minor (`[1.92.7.1,1.93)`), never open-ended: toolkits such as imgui-java are not semver, and a published POM carries only the range (Maven ignores `prefer`), so an open range lets Maven consumers resolve an untested release. Raise the cap when moving to a new minor. Only runtime classpaths resolve the range, so their first resolution (and the first after Gradle's dynamic-version cache expires) needs network access.

Libraries that the consuming application (or another runtime dependency) already supplies at runtime are `compileOnly` only: jMonkeyEngine in `jme3`, declared non-transitive (`transitive = false`) so jME's own dependencies stay off the compile and Javadoc classpath and the LWJGL modules the host compiles against are declared explicitly; and the LWJGL modules a host or backend compiles against that arrive at runtime with jME or imgui-java (e.g. `lwjgl-sdl`, `lwjgl-glfw`). An application that calls a library itself, such as `examples`, declares it as `implementation`.

```groovy
compileOnly("org.jmonkeyengine:jme3-core:${rootProject.ext.jmonkeyVersion}") { transitive = false }
compileOnly "org.lwjgl:lwjgl-sdl:${rootProject.ext.lwjglVersion}"
```

Bindings that only an optional variant uses, and that the application supplies (`lwjgl-opengles`, `lwjgl-vulkan`), are `compileOnly` with no runtime scope; their JPMS counterpart is the plain `requires static` exception in `architecture/modules.md`. They are absent from the test classpath too, except where a test needs them (Vulkan parameter types in tested signatures: `testCompileOnly` + `testRuntimeOnly`; classes under test that must link: `testRuntimeOnly`; see `testing/test-writing.md`).

Native libraries are `runtimeOnly` with one declaration per platform classifier: `natives-windows`, `natives-linux`, `natives-macos` and `natives-macos-arm64`. The exception is `lwjgl-vulkan` in `examples`, which declares only the macOS classifiers (they provide MoltenVK); Linux and Windows use the system Vulkan loader.
