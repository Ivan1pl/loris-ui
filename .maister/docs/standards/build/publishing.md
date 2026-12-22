# Publishing

### Publishing
The root `plugins.withId('maven-publish')` hook configures publishing for every library module: sources and Javadoc jars (`java { withSourcesJar(); withJavadocJar() }`), one `maven` publication `from components.java`, the shared POM metadata (url, developer, scm) and each module's single license (see License per Subproject). No `repositories` are configured: `./gradlew publishToMavenLocal` installs the artifacts locally and releases go to Maven Central (see Maven Central); `examples` is not published.

Each library module sets its own POM name and description in its `build.gradle`, after the `plugins` block. Both are required; a module missing either fails POM generation with a `GradleException` naming the module. A string wrapped to stay within 120 columns ends the line with the `+` and continues with an 8-space indent, because a line starting with `+` is parsed as a new statement with a unary plus.

```groovy
description = 'Toolkit-agnostic LorisUI API: a declarative component model for game menus and HUDs, screens, ' +
        'and the backend port that renders them.'
ext.pomName = 'LorisUI API'
```

The hook runs when `maven-publish` is applied, before the rest of the module's script has set these values, so per-module values are read through providers evaluated when the POM is generated. Inside `pom {}`, qualify every project property with `project.` (`project.provider`, `project.ext.pomName`, `project.description`): a bare `ext` or `description` there binds to the POM object, not the project.

### Maven Central
Releases are uploaded to Maven Central through the Central Portal by the `com.gradleup.nmcp` plugins, which upload the existing `maven` publications and configure none of their own. The root project applies `com.gradleup.nmcp.aggregation`, the only place that sets the plugin version, and adds every subproject to its `nmcpAggregation` configuration; the root `plugins.withId('maven-publish')` hook applies `com.gradleup.nmcp`. A new library therefore needs no registration, and projects without `maven-publish` are ignored.

```
./gradlew publishAggregationToCentralPortal -Psign
```

- The task uploads all libraries as one deployment. `-Psign` is required, because Central rejects unsigned files, and so is a version that does not end in `-SNAPSHOT`.
- Keep `publishingType = 'USER_MANAGED'`: the upload is only validated and then waits for a manual "Publish" in the Central Portal, because a published release can never be changed or removed.
- The Central Portal user token is read from the Gradle properties `centralPortalUsername` and `centralPortalPassword`. Set them in `~/.gradle/gradle.properties` or as `ORG_GRADLE_PROJECT_*` environment variables, never in the repository. Only the upload tasks need them; they fail without them, and every other task runs without.
- `./gradlew nmcpZipAggregation -Psign` builds the uploaded bundle (`build/nmcp/zip/aggregation.zip`) without uploading it; use it to inspect a release first.

### Signing
Signing is opt-in: only when the `sign` Gradle property is present (`./gradlew publishToMavenLocal -Psign`) does the root `plugins.withId('maven-publish')` hook apply the `signing` plugin and sign the `maven` publication with the local `gpg` command (`useGpgCmd()`). The publish tasks then add an `.asc` signature for each published file and need the maintainer's key in the local GnuPG keyring. Without the property there are no sign tasks, so builds and unsigned local publishing need no key. Only the property's presence counts, not its value; do not set it in a `gradle.properties` file.

```groovy
if (providers.gradleProperty('sign').present) {
    apply plugin: 'signing'
    signing {
        useGpgCmd()
        sign publishing.publications.maven
    }
}
```

`gpg-agent` asks for the passphrase, so the build holds no secret. Never give Gradle the passphrase or the key (`signing.password`, `signing.secretKeyRingFile`, in-memory keys), neither in the repository nor in `~/.gradle/gradle.properties`; only the non-secret `signing.gnupg.keyName` may be set there to choose the key. The Gradle daemon has no terminal, so the prompt needs a graphical pinentry or a key already unlocked in the agent.

### License per Subproject
Every published artifact carries exactly one license: its POM lists one `<license>`, and its jar and sources jar contain that license's text as `META-INF/LICENSE`. The root publishing hook reads both from a lazy per-project `ext.license` map (`name`, `url`, `file`), which defaults to Apache-2.0 with the root `LICENSE` and fails the build when the declared file does not exist. Do not add a second `<license>` to a POM or extra notice files to `META-INF/`.

Code derived from MIT-licensed projects (Dear ImGui, imgui-java) is never mixed into an Apache-2.0 module. It lives in its own MIT-only subproject with its own `LICENSE` file (the upstream copyright lines plus the maintainer's), and each ported source file keeps its MIT header. That subproject sets `ext.license` after its `plugins` block, next to `description` and `ext.pomName`:

```groovy
ext.license = [
        name: 'The MIT License',
        url : 'https://opensource.org/license/mit',
        file: file('LICENSE'),
]
```

Such a subproject is an internal helper of the module that uses it: it exports its package only to that module (see `architecture/modules.md`), and the using module depends on it with `implementation`.
