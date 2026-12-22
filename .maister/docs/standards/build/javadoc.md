# Javadoc Build

### Javadoc Gate
Javadoc is a failing build gate for every library module. The root `plugins.withId('maven-publish')` hook runs `javadoc` with strict doclint and makes `check` depend on `javadoc`, so `./gradlew build`, `check` and `publishToMavenLocal` fail on any Javadoc warning. Only modules that apply `maven-publish` get the gate, so `examples` is not linted. Fix warnings instead of relaxing the options; do not add `links` to external Javadoc, so the gate needs no network access.

```groovy
tasks.named('javadoc', Javadoc) {
    options.addBooleanOption('Xdoclint:all', true)
    options.addBooleanOption('Werror', true)
}

tasks.named('check') {
    dependsOn 'javadoc'
}
```

### Javadoc Excludes `impl` and Qualified-Exported Packages
Generated Javadoc documents only packages exported to every module. A module with `impl` packages excludes them from the `javadoc` sources and passes the main source directories as `-sourcepath`, so javadoc still resolves the `impl` types without documenting them. Use this exact form (Gradle has no `options.sourcepath`):

```groovy
tasks.named('javadoc', Javadoc) {
    exclude '**/impl/**'
    options.addPathOption('sourcepath').value = sourceSets.main.java.srcDirs.toList()
}
```

Any library module that gains an `impl` package adds the same block to its `build.gradle`; the root Javadoc gate does not exclude `impl` packages by itself. A package exported only to another LorisUI module (a qualified export) is not public API either, so its module excludes it the same way, by its path (e.g. `exclude 'com/ivan1pl/lorisui/imgui/vulkan/**'`), and the generated Javadoc is the module page only.

### Aggregated Javadoc Site
`./gradlew :javadocs:aggregateJavadocs` collects the Javadoc of every library module into `javadocs/build/javadocs`: one folder per library, named after its artifact and holding the unmodified output of its `javadoc` task, and an `index.html` that shows them in one tab each. The task is run on demand; `build` and `check` do not depend on it.

- Never post-process the copied Javadoc or generate a second, combined one: each library keeps its own module page, and one Javadoc run cannot mix named modules with the non-modular `jme3`.
- The task finds the libraries itself, by their `maven-publish` plugin, so a new library needs no registration and `examples` stays out. It looks them up inside its lazy configuration block, not at the top level of `javadocs/build.gradle`, because `javadocs` is evaluated before the library modules have applied their plugins.
- The page source is `javadocs/src/index.html`, one self-contained file (inline CSS and script, no external resources). It never lists the libraries: the task replaces its `@libraries@` token with the comma-separated folder names and declares that list as a task input.

```groovy
tasks.register('aggregateJavadocs', Sync) {
    into layout.buildDirectory.dir('javadocs')

    List<String> libraryNames = []
    rootProject.subprojects.findAll { it.plugins.hasPlugin('maven-publish') }.each { library ->
        libraryNames << library.name
        from(library.tasks.named('javadoc')) {
            into library.name
        }
    }
    // index.html with its token replaced; see javadocs/build.gradle
}
```
