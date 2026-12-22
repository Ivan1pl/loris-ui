<!-- Maintained by maister — edit the source documents, not this file. -->
# Documentation Index

A map of this project's documentation: one entry per file, saying what it is for and when to open it. Open the files themselves; an entry never holds their content.

## Project documentation

### System Architecture (`project/architecture.md`)
How the modules, the `Backend` port, the frame and input flows and the screen lifecycle fit together, and which limitations are accepted. Open before changing a module boundary, a frame step or a lifecycle rule.

### Manual Testing (`project/manual-testing.md`)
How to verify by hand what unit tests cannot reach: the examples, native lifecycle, renderers, input, and visuals such as lines and arrows. Open before a release, after native or renderer changes, and on an imgui-java upgrade.

### Roadmap (`project/roadmap.md`)
Open work only, as dependency-ordered phases with effort estimates, plus the current state and known gaps. Read it before proposing new features or scope changes.

### Tech Stack (`project/tech-stack.md`)
Language and toolchain versions, libraries and their dependency scopes, build, test and publishing setup. Read it before adding or upgrading a dependency.

### Project Vision (`project/vision.md`)
What LorisUI is for: its target users, key features, success criteria, differentiators and firm constraints. Open when a question is about product scope.

## Standards: global

### Coding Style (`standards/global/coding-style.md`)
Naming, the Checkstyle gate and `.editorconfig`, small focused functions, dead code removal, no backward-compatibility shims, DRY.

### Commenting (`standards/global/commenting.md`)
When to comment, no change-history comments, and the Javadoc requirements for exported API (contract, null semantics, threading; shared phrasings), stating a behavior once and linking to it, and no references to external specs.

### Conventions (`standards/global/conventions.md`)
Project structure, documentation upkeep, version control, dependencies, a lightweight solo-maintainer process, never committing build or IDE outputs, standards as rules with INDEX entries as pointers, and project docs that describe architecture rather than implementation details.

### Error Handling (`standards/global/error-handling.md`)
Clear messages, fail fast, specific exceptions, handling at boundaries, guaranteed cleanup.

### Minimal Implementation (`standards/global/minimal-implementation.md`)
Build only what is needed; no stubs, speculative abstractions or unused code.

### Validation (`standards/global/validation.md`)
Validate early at boundaries with specific messages and allowlists, consistently across entry points.

## Standards: architecture

### Component Model & Backend Extension (`standards/architecture/component-model.md`)
How components, backends and hosts plug together. Read in full before: marker interfaces and base classes, `Font` handles, the `Backend` port, logical window size, the sRGB framebuffer, renderer and style-applier registration, custom components.

### Modules (`standards/architecture/modules.md`)
The layered module chain, what each layer may depend on, package and JPMS naming, `requires` / `requires static` / qualified-export rules, and the MIT-only helper modules.

## Standards: java

### Class Design (`standards/java/class-design.md`)
Field and getter conventions, unmodifiable collections, `@Override`, `@SuppressWarnings` and `@SafeVarargs`.

### Error Handling (`standards/java/error-handling.md`)
Which exception for which failure, argument-check order, native result codes, multi-step and deferred teardown, host rules, and the null convention.

### Java Formatting (`standards/java/formatting.md`)
How Java source is laid out. Read in full before: indentation, braces, line length and wrapping, import layout, member ordering.

### Language (`standards/java/language.md`)
Java 25 only; sealed hierarchies, pattern `switch`, records only for data carriers, `var` and stream usage.

### Naming (`standards/java/naming.md`)
Type role suffixes, the `ImGui` prefix rule, camel-cased acronyms, generic type parameter names.

## Standards: components

### Builders (`standards/components/builders.md`)
The nested `Builder` shape, dynamic `Supplier` properties, callbacks and their gated triggers, the enabled state with `disabledStyle`, and backend-consumed requests.

### Renderers and Styles (`standards/components/renderers-and-styles.md`)
The renderer and style-applier shape, IDs, enabled and disabled drawing, input and mouse-transparency window flags, push/pop balance, colors, textures, cross-frame input state helpers, and keyboard-focus registration.

## Standards: build

### Gradle Dependencies (`standards/build/dependencies.md`)
How library versions and dependency scopes are declared. Read in full before: adding or upgrading a dependency, shared versions, choosing a scope, toolkit version ranges, optional bindings, native libraries.

### Javadoc Build (`standards/build/javadoc.md`)
How Javadoc is linted, filtered and collected by the build. Read in full before: the Javadoc gate, a new `impl` package or qualified export, the aggregated site.

### Gradle Project Setup (`standards/build/project-setup.md`)
How the Gradle build and its modules are set up. Read in full before: adding or naming a module, applying plugins, shared configuration in the root script, the Checkstyle gate, automatic module names, example run tasks.

### Publishing (`standards/build/publishing.md`)
How library artifacts are described, licensed, signed and released. Read in full before: POM metadata, local publishing, a Maven Central release, signing, credentials, module licenses and MIT-derived code.

## Standards: testing

### Test Writing (`standards/testing/test-writing.md`)
Behavior-focused tests, the JUnit and Mockito setup, fakes instead of native types, native-free seams and gating tests, argument-check order tests, async test techniques, and what is left to manual testing.
