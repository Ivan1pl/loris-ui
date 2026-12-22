# Gradle Project Setup

### Gradle Wrapper and Groovy DSL
Build with the Gradle wrapper (`./gradlew`, pinned to 9.6.0). Build scripts use the Groovy DSL (`*.gradle`), not the Kotlin DSL.

### Module Naming and Registration
Subprojects live in short directories (`api`, `imgui`, `jme3`, ...) and published ones are renamed to `loris-ui-<dir>` in `settings.gradle`. Inter-module dependencies reference the renamed path (`project(':loris-ui-api')`). Non-published modules (`examples`, `javadocs`) keep their directory name.

```groovy
include 'foo'
project(":foo").name = "loris-ui-foo"
```

### Plugins per Module Type
Library modules apply `java-library` and then `maven-publish`, in that order: the root publishing hook runs when `maven-publish` is applied and needs the `java` extension and `components.java`, which `java-library` creates. The non-published demo module applies only `java`, and `javadocs`, which has no Java sources, only `base`. The root project has no sources and applies only `com.gradleup.nmcp.aggregation` (see Maven Central in `build/publishing.md`). Root `allprojects` applies `checkstyle` to every Java project, and `com.gradleup.nmcp` and, with `-Psign`, `signing` to every library module.

### Shared Configuration in `allprojects`
Group (`com.ivan1pl.loris-ui`), version, repositories (`mavenCentral()` only), the Java toolchain, Checkstyle, the JUnit Platform, the publishing configuration (see `build/publishing.md`), signing (see Signing in `build/publishing.md`) and the Javadoc gate (see Javadoc Gate in `build/javadoc.md`) are set once in root `allprojects`. Subprojects must not redeclare them.

These settings use lazy hooks, because `allprojects` runs before the subprojects apply their plugins: a plain `java { }` or `test { }` block there fails, since the `java` extension and `test` task don't exist yet. Use `plugins.withId('java')` (it also fires for `java-library`), `plugins.withId('maven-publish')` and `tasks.withType(Test).configureEach`:

```groovy
allprojects {
    plugins.withId('java') {
        java {
            toolchain {
                languageVersion = JavaLanguageVersion.of(25)
            }
        }

        apply plugin: 'checkstyle'
        checkstyle {
            toolVersion = rootProject.ext.checkstyleVersion
            configDirectory = rootProject.layout.projectDirectory.dir('config/checkstyle')
            maxWarnings = 0
        }
    }

    plugins.withId('maven-publish') {
        // sources and Javadoc jars, the `maven` publication, signing and the Javadoc gate; see build/publishing.md and build/javadoc.md
    }

    tasks.withType(Test).configureEach {
        useJUnitPlatform()
    }
}
```

The toolchain only selects an installed JDK 25 (no toolchain auto-provisioning plugin, so nothing is downloaded).

### Checkstyle Gate
Checkstyle is a failing build gate for the main and test sources of every Java project (`checkstyleMain` and `checkstyleTest` attach to `check`). The rules live once at the root in `config/checkstyle/checkstyle.xml` (`severity` `error`), with file-specific exceptions in `config/checkstyle/suppressions.xml`; subprojects have no Checkstyle configuration of their own. Keep `maxWarnings = 0` and the default `ignoreFailures = false`. Fix violations instead of suppressing them; add a suppression only for a deliberate, documented exception (e.g. the internal `ImGuiState` flag holder keeps its public static fields). A repository-root `.editorconfig` keeps editors in line with the same rules; there is no auto-formatter.

### Automatic Module Name for Non-Modular Libraries
A library module without a `module-info.java` (`jme3`) sets a stable automatic module name in its jar manifest, following the `lorisui.<module>` naming in `architecture/modules.md`. No compiler module-patching arguments are used.

```groovy
tasks.named('jar', Jar) {
    manifest {
        attributes('Automatic-Module-Name': 'lorisui.jme3')
    }
}
```

### Example Run Tasks
The `examples` module registers one `JavaExec` task per example entry point instead of applying the `application` plugin. The tasks are registered in a loop over one shared list of examples, which `runAllExamples` reads too, so an example is added in one place. Each task sets `group = 'application'`, a description (for jME examples, naming the jME renderer), `classpath = sourceSets.main.runtimeClasspath` and the main class, and passes `--enable-native-access=ALL-UNNAMED` so imgui-java and LWJGL load native code without restricted-method warnings. A system property that an example reads is passed through explicitly with `systemProperty` and `providers.systemProperty(...)`, because `JavaExec` does not inherit the Gradle JVM's properties (e.g. `lorisui.example.gpuDebug`).

`runAllExamples` (group `application`) starts all examples at once, each in its own JVM:
- It is not a `dependsOn` aggregate (a `JavaExec` task blocks until its window closes and one project's tasks run one after another), and it does not use `project.javaexec`, which was removed in Gradle 9. Its task class is declared in `examples/build.gradle` (its single source) with injected `ExecOperations` and `FileSystemOperations` and every property annotated, because Gradle rejects unannotated task properties.
- It passes the toolchain launcher explicitly, because `ExecOperations.javaexec` does not apply the toolchain convention; Java 25 stays defined only in the root build.
- Each JVM gets its own LWJGL natives folder (`org.lwjgl.system.SharedLibraryExtractPath`) under the task's temporary directory, deleted when that example exits, because JVMs starting together race on LWJGL's shared extraction directory.
- One failing example does not stop the others; after all have exited the task throws a `GradleException` naming every failed example.
