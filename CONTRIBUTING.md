# Assembler Core contributing guidelines

Refer to this when contributing; it can change at any time. These aren't hard rules. They describe how a maintainer thinks about a contribution during design, implementation and review.

Old code doesn't always follow these guidelines. Follow them when you touch old code, but don't reformat legacy code just to match.

## Scope

Assembler Core is a client-side Minecraft mod that integrates Dear ImGui with Minecraft, allowing ImGui interfaces to be rendered and styled within the game. It is also a config library: mods describe their settings as a class, and Assembler Core stores them as TOML and provides a config screen for them. Its features should support those purposes while keeping the project maintainable and discoverable.

Whether an addition fits is a balance between its:

- usefulness,
- complexity,
- necessity for compatibility,
- performance impact,
- continued support by the authors or other interested parties.

Open an issue to discuss whether a feature is in scope before designing or implementing it. Some design choices warrant discussion too, to avoid wasted work.

## Structure of the guidelines

The rest of this document is split into the following categories:

- **Building and project layout:** how to build and run the mod, and how the repository is organized.
- **Multiloader architecture:** how code is shared across loaders and versions, and the rules that come with it.
- **General design considerations:** broad guidelines to keep in mind when designing features.
- **API conventions:** guidelines for the addon-facing API.
- **Coding rules:** house rules for all Java code.
- **Implementation guidelines:** guidelines for implementation code.
- **Rendering and resource lifecycle:** how rendering and graphics resources should be integrated with Minecraft.
- **Styling and theming:** guidelines for ImGui styling and customization.
- **Input handling:** how input should be integrated with Minecraft.
- **Mixins:** when and how to use mixins.
- **Documentation:** guidelines for Javadocs.
- **Code formatting:** specific Java code formatting standards.
- **Testing:** how to verify your changes.
- **Adding a new Minecraft version or loader:** maintainer steps for expanding the version matrix.
- **Checklist before submitting a pull request:** smaller things to keep in mind when submitting a PR.

## Building and project layout

- **Java 25+ to run Gradle itself** (Stonecutter 0.10 requires it). Compile toolchains should match the Java version required by each supported Minecraft version and are auto-provisioned by the Foojay resolver.
- `./gradlew buildAll` builds every Minecraft version and loader combination and collects the jars into `build/libs/<mod version>/`.
- Use the relevant version and loader subproject's `runClient` task to launch the game, for example `./gradlew :1.21.1-fabric:runClient`.
- CI should run `buildAll` on every push and pull request.

The repository is organized around a shared source tree and per-loader build scripts:

```text
settings.gradle.kts
stonecutter.gradle.kts
stonecutter.properties.toml
build.fabric.gradle.kts
build.forge.gradle.kts
build.neoforge.gradle.kts
src/client/java/...
src/main/resources/
src/testmod/
versions/<mc>-<loader>/
```

The exact contents depend on the supported loader and Minecraft version matrix. In general:

- `settings.gradle.kts` configures the plugins and Stonecutter version/loader combinations.
- `stonecutter.gradle.kts` configures the active version, constants, tags, swaps and shared build tasks.
- `stonecutter.properties.toml` contains structured properties for mod metadata, dependencies, publishing and version-specific configuration.
- `build.<loader>.gradle.kts` contains loader-specific build configuration.
- `src/client/java/` contains client-only code, including rendering and GUI integration.
- `src/main/resources/` contains mixin configuration and assets.
- `src/testmod/` is a separate mod with demos of the library. It is never published. Run it with the `runTestmodClient` task, for example `./gradlew :1.21.1-fabric:runTestmodClient`.
- `versions/<mc>-<loader>/` contains the generated Stonecutter subprojects.

`fabric.mod.json`, `neoforge.mods.toml` and `mods.toml` are generated from the `modAssembler` block in each `build.<loader>.gradle.kts`, using values from `stonecutter.properties.toml`. Only the test mod has metadata files of its own. Avoid duplicating version-specific metadata across files when it can be maintained centrally.

### Stonecutter

The project is maintained with [Stonecutter](https://stonecutter.kikugie.dev/wiki/): one `src/` tree is preprocessed into a subproject per Minecraft version and loader under `versions/`.

`src/` itself is not compiled directly. It is written in the **active version's** comment state. Change the active version only through the *Set active project to …* Gradle tasks (group `stonecutter`), never by hand, so the comment state in `src/` always matches the active project.

See the [Stonecutter wiki](https://stonecutter.kikugie.dev/wiki/) for comment syntax, swaps such as `/*$ name */`, and structured properties.

When adding or changing version-specific code:

- Prefer Stonecutter preprocessing and swaps over scattered version checks.
- Keep version-specific differences localized.
- Make sure the active comment state is correct before committing.
- Do not edit generated sources under `versions/`; edit the shared sources instead.
- Check that preprocessing produces the intended result for every affected version and loader.

## Multiloader architecture

The project supports multiple mod loaders. Common code must not call loader-specific APIs directly. Loader-specific functionality should be exposed through a shared platform abstraction.

- Keep the shared contract in a platform interface or equivalent abstraction. Common code should depend on that contract rather than Fabric, Forge or NeoForge implementations.
- Loader implementations belong in loader-specific packages, such as `impl/fabric/`, `impl/forge/` and `impl/neoforge/`.
- Use Stonecutter conditional blocks to ensure only the appropriate implementation is compiled for each loader and Minecraft version.
- Keep loader entrypoints separate. Fabric entrypoints should use the project's configured entrypoint mechanism; Forge and NeoForge entrypoints should use their respective mod entrypoint annotations.
- Keep loader-specific registration and event wiring inside the corresponding loader implementation.
- Do not introduce a dependency on one loader's API into shared code merely to avoid a small amount of abstraction.

Because Assembler Core is purely client-side, its loader integrations should be designed around client initialization, rendering, input and resource management. Do not introduce server-side entrypoints or server functionality unless the project's scope changes.

### Client-only classloading

All Assembler Core functionality is client-side. Minecraft client classes and rendering APIs may therefore be used in client source sets.

Still keep client-only code in the appropriate client source set and avoid accidentally exposing implementation details through shared or addon-facing interfaces. Keep loader-specific client initialization in the corresponding loader integration.

## Version differences

Prefer writing code against the modern vanilla API and letting Stonecutter handle older versions where a suitable replacement or backport exists.

- Use the modern vanilla name in shared source code when the project's configured replacements provide the older-version equivalent.
- Keep compatibility replacements in the Stonecutter configuration rather than adding conditional imports throughout the codebase.
- When a version genuinely requires different behavior or an API has no suitable replacement, use a localized conditional block or a small compatibility abstraction.
- Check the actual mappings and vanilla sources for each supported version rather than assuming that similarly named methods behave identically.
- Keep backports under a dedicated package such as `impl/backport/`.

Backports should remain faithful to their modern vanilla counterparts. Do not add or remove behavior from a backport simply to make it more convenient for Assembler Core. Only change it to fix breakage or to synchronize changes made to the corresponding vanilla implementation.

When working on version-specific rendering or graphics integration, pay particular attention to changes in:

- Minecraft's rendering pipeline and render-state management.
- Window and framebuffer handling.
- GUI scaling and coordinate conventions.
- Input event APIs and key mappings.
- Resource reload and graphics resource lifecycle.
- OpenGL or other graphics API interactions exposed by Minecraft or its dependencies.

Do not assume that a rendering or input implementation that works on one Minecraft version will behave identically on another.

## General design considerations

When designing a feature, keep these goals in mind:

- **Simplicity:** features should be easy to use, hard to misuse, reasonably self-contained, sufficiently capable without being loaded with niche features, and not overly abstract.
- **Familiarity:** reuse or extend existing designs and patterns in the mod, Minecraft or Dear ImGui.
- **Extensibility:** keep the design open for future expansion without needing to break existing APIs.
- **Portability across loaders and versions:** additions should not be closely coupled with one loader's API or one Minecraft version.
- **Performance:** additions should be fast to initialize and execute, have low or zero allocation overhead where practical, and account for extreme use cases such as frequent rendering and large numbers of UI elements.
- **Consistency:** keep the integration between Minecraft and ImGui predictable. Avoid behavior that surprises users familiar with either system.

Think about the addon-facing API in isolation, without influence from the underlying implementation, the way a regular user of the API would see it. This helps find missing coverage, bad return values or parts that could be improved.

## API conventions

This section covers the addon-facing API. Keep implementation details separate from classes and methods intended for other mods or integrations to use.

### Backwards compatibility

The mod is alpha, so formats and APIs may break between releases. Once 1.0 is released, strong backwards compatibility guarantees apply: **addon authors shouldn't need to update their source code when they update Assembler Core**, with these exceptions:

- Minecraft updates may force related API breaks. Preserve compatibility where possible; deprecated code that needs non-trivial updates may be removed.
- Experimental APIs might be broken if necessary.
- Some breaking changes cannot be avoided. Discuss these with the team beforehand; deprecating is always an option.

### Targeted Minecraft versions

The supported Minecraft versions and loaders are defined in `settings.gradle.kts`.

- New features should target the newest supported version; maintainers should port or cherry-pick them to the other supported version and loader combinations when applicable.
- Backport pull requests for older versions will generally be accepted, depending on how many changes are required.
- Keep version-specific API differences out of the public API when a shared abstraction can reasonably hide them.

### Discouraged API design patterns

- Avoid the `Api.INSTANCE` pattern in favor of static methods where appropriate. Internal platform abstractions are not public API and may use an instance when needed.
- Avoid unnecessary use of generics, unless vanilla or the underlying library mandates them or there is a good reason.
- Return `Optional` for values that may be missing (see [coding rules](#coding-rules)). For fields, parameters and similar, prefer `@Nullable` over `Optional`.
- Avoid requiring the user to cast to a subtype if possible.
- Avoid exposing Java `record`s as public API: records expose more than necessary and are hard to evolve. Prefer an interface implemented by an implementation record.
- Always make constructors `private` in utility classes (final class, private constructor).
- Avoid constant interfaces (an interface never meant to be implemented, only holding `static final` fields); use a utility class instead.
- Builders can be used instead of constructors or factory methods with large numbers of parameters.

### Annotations

- Nullable members, parameters or return values must be annotated with `@Nullable` (JSpecify). Anything not marked nullable can be assumed non-null; never use `@NotNull`, it is implicit.
- Deprecated API members should have the `@Deprecated` annotation plus a Javadoc `@deprecated` comment with migration instructions. Avoid `forRemoval = true` unless the API is experimental.
- Experimental API classes should be marked `@ApiStatus.Experimental`.
- `@ApiStatus.Internal` marks implementation packages. Addon-facing API packages should stay free of it.

### Naming

- Names must be readable on their own (see [coding rules](#coding-rules)). Match Mojang-mapped vanilla names, Dear ImGui terminology and the surrounding code.
- If a class only contains getter methods, the `get` prefix may be omitted where appropriate.
- Prefer names that communicate whether a method operates on Minecraft state, ImGui state or the integration between them.

### Events

- Prefer the loaders' own event buses over mixins for anything event-shaped (see [mixins](#mixins)).
- Events should use dedicated callback interfaces: `@FunctionalInterface`s with uniquely named methods, so a handler can implement several at once.
- Pass the most specific type and the context the listener is expected to use, without excess.
- Keep event callbacks predictable about which thread they run on. Document thread requirements where they are not obvious.

## Config library

The TOML parser and the loading and saving of configs live in the `config/` subproject. It is plain Java 17, built once for every Minecraft version and usable without the mod, so it must not depend on Minecraft or a loader, and Stonecutter comments do not work in it. Callers pass in the directory their files go in. Every mod jar bundles it. The config screen is part of the mod. Run the library's tests with `./gradlew :assembler-config:test`.

## Coding rules

These house rules apply to all Java code in the mod:

- **No reflection**, except to inspect config classes. Never use `java.lang.reflect.*` or introspect classes at runtime; pass values explicitly through constructors, builders or records. The only allowed `.class` uses are those required by frameworks, such as `@Mixin(TargetClass.class)`, event class tokens passed to a loader's event bus, and `Class<T>` parameters of class-keyed registration APIs.
    - The exception is the config library, which has to read the fields, types and annotations of a mod's config class to save it and build its screen. Keep that reflection in the `impl/config/` package, inspect only the classes a mod registered as configs (and the types of their fields), and report unsupported types when the config is registered rather than later.
- **Use the appropriate serialization system.** When working with Minecraft JSON or NBT data, prefer Mojang's `Codec`, `MapCodec` and `RecordCodecBuilder` APIs with `JsonOps.INSTANCE` or `NbtOps.INSTANCE`. Do not manually walk JSON trees or perform string round-trips when a codec is suitable.
- **No `null` returns.** A missing value must be expressed in the type system: return `Optional<T>`. The exception is a signature you do not control, such as an override of a vanilla, loader or library method that already returns `null`, an implementation of such an interface or callback, or a similar case. Annotate those `@Nullable` (JSpecify), and do not touch their other annotations. This rule is about return values only: for fields, parameters and similar, prefer `@Nullable`.
- **No boolean flag parameters.** Do not write methods whose `boolean` parameter changes what the method does; callers cannot tell what `true` means. Use separate well-named methods or an enum/record parameter. Booleans as data (fields, record components, constructor parameters that are just stored) are fine.
- **No inline fully-qualified names.** Always add an `import` and use the simple name in signatures, bodies, casts, `instanceof` expressions and generics. Exceptions: when two types share a simple name, qualify only the clashing one; Javadoc `{@link}` and `{@linkplain}` references may be fully qualified when the class is not imported.
- **Readable variable names.** Names must be understandable regardless of context: `packet`, not `p`; `graphics`, not `g`. Well-known modding abbreviations are fine: `mc`, `ctx`, `buf`, `id`, `pos`, coordinates `x`/`y`/`z`/`w`/`h`/`u`/`v` in GUI and math code, catch parameter `e`, loop counters `i`/`j`/`k` in tiny obvious loops, and single-letter generic type parameters.
- **Prefer method references over forwarding lambdas.** If a lambda only forwards its arguments unchanged, use a method reference; use a lambda only when it transforms, filters, captures or wraps the arguments.

## Implementation guidelines

### Simplicity

- Prefer simple code that's easy to debug and reason about over the shortest possible implementation.
- Limited duplication can be better than indirection, unless the code is complex or used several times.
- Indirections (lambda methods, method splitting, recursion, complex class hierarchies) can make code harder to read; weigh them against their benefits.
- Functional interfaces should be designed for maximal readability and only used when necessary: ask for concrete objects, do not include superfluous methods, and consider having the user implement a larger interface as a class.
- The overall complexity of a module should not be ignored in favor of the simplicity of each individual piece, and vice versa.

### Code quality

- Strongly validate inputs to detect misuse. Throw in the first method that can reasonably detect misuse; precondition assertions such as `Objects.requireNonNull` for non-null parameters are strongly encouraged.
- Use the weakest suitable interface or class when exposing anything without harming expected uses, but prefer `Collection` over `Iterable`.
- Non-trivial reused (directly or derived) inline constants should be moved to `static final` fields.
- Do not introduce new javac warnings.

### Thread safety

Minecraft and the rendering integration may involve multiple threads, especially the render thread, resource reload workers and other asynchronous tasks. Shared state must be considered on a case-by-case basis.

- Prefer keeping graphics and ImGui state confined to the render thread unless the relevant API explicitly supports access from another thread.
- Schedule work that modifies rendering state or GPU resources onto the appropriate render thread.
- If data must be shared between threads, define clearly which thread owns it and how updates are published.
- Use locking for infrequent shared accesses or a copy-on-write strategy where lock-free reads and thread-safe writes are appropriate.
- Lazily initialized caches accessed from multiple threads require safe publication. A `volatile` field and an intermediate variable can be used to avoid repeated volatile reads:

```java
private volatile Stuff cachedStuff = null;

private Stuff stuff() {
    Stuff stuff = this.cachedStuff;

    if (stuff == null) {
        this.cachedStuff = stuff = compute();
    }

    return stuff;
}
```

- Read-only access from multiple threads does not need synchronization if the data is safely published and never mutated.

## Rendering and resource lifecycle

Rendering integration should respect Minecraft's rendering lifecycle and avoid interfering with other mods or Minecraft itself.

- Render ImGui through the appropriate Minecraft rendering hook rather than creating an independent rendering loop.
- Keep rendering code in the client source set and use the correct render phase for the intended UI.
- Preserve Minecraft's rendering state. Any state changed by the integration must be restored or managed through the relevant rendering abstractions.
- Avoid assuming that the current framebuffer, shader, viewport or render target is always the same.
- Do not perform expensive resource creation or destruction every frame.
- Initialize graphics resources at an appropriate lifecycle point and release them when they are no longer needed.
- Handle window resizing, framebuffer recreation, GUI scale changes and resource reloads.
- Avoid retaining stale references to GPU resources after Minecraft recreates them.
- Keep the rendering integration compatible with other mods that also modify the rendering pipeline.
- Avoid unnecessary allocations in per-frame rendering code, particularly temporary collections, wrapper objects and strings.
- Do not block the render thread on file access, network operations or expensive computations.

Rendering changes should be tested in-game, not only by checking that the code compiles. A change can compile successfully while still breaking render state, clipping, scaling or resource lifecycle behavior.

## Styling and theming

The purpose of the styling API is to let users customize the appearance of ImGui interfaces while keeping the integration predictable.

- Prefer exposing meaningful style properties over requiring users to modify internal rendering state.
- Keep defaults usable without requiring additional configuration.
- Make it possible to customize colors, spacing, rounding, borders, padding and other supported ImGui style properties where appropriate.
- Keep style values consistent with Dear ImGui's own terminology and behavior where possible.
- Avoid adding multiple ways to configure the same property unless there is a clear use case.
- Make the relationship between Minecraft's UI scale and ImGui's dimensions clear.
- Keep style changes scoped appropriately. A theme or style intended for one interface should not unexpectedly affect unrelated interfaces.
- Avoid silently overriding user-configured styles during rendering or resource reloads.
- Document defaults, units, valid ranges and any limitations of exposed style properties.
- When adding a new style option, consider whether it belongs in a reusable theme, a per-interface configuration or a lower-level ImGui style API.

Minecraft-inspired styling should be optional. Do not force Minecraft's visual style onto every ImGui interface; the library should also support interfaces that use Dear ImGui's conventional appearance.

## Input handling

Input integration must make ImGui and Minecraft behave predictably when they share the same window.

- Route keyboard, mouse, scroll and character input to the appropriate system.
- Respect ImGui's capture state when deciding whether Minecraft should also receive an input event.
- Avoid consuming input unconditionally. Minecraft should continue receiving input when ImGui does not need it.
- Handle focus changes, screen transitions and input release events so keys and buttons do not become stuck in a pressed state.
- Keep input handling consistent across supported loaders and Minecraft versions.
- Account for GUI scaling and coordinate conversion when translating mouse positions.
- Avoid processing the same input event more than once.
- Document any input priority rules or cases where Minecraft input is intentionally suppressed.

Test input behavior with both ImGui interfaces and ordinary Minecraft screens. In particular, verify keyboard focus, mouse capture, scrolling, dragging and interactions when opening or closing interfaces.

## Mixins

When a feature needs to touch vanilla code, decide in this order:

1. **Loader/platform API first:** if Fabric API events or the Forge/NeoForge equivalents can do it, use those instead of a mixin. Put shared contracts behind the platform abstraction.
2. **Subclass:** if your code creates (or can create) the object itself, prefer a plain Java subclass; no mixin at all.
3. **MixinExtras:** if a mixin is truly needed, wrap or modify **one** call or value (`@WrapOperation`, `@WrapWithCondition`, `@ModifyExpressionValue`, `@ModifyReturnValue`, `@ModifyReceiver`, `@ModifyArg`, `@ModifyArgs`, `@ModifyConstant`, `@Local`) instead of `@Inject` plus `ci.cancel()` at `HEAD`, `TAIL` or `RETURN`. See the [MixinExtras wiki](https://github.com/LlamaLad7/MixinExtras/wiki).

### Targeting and house style

- The house style for pinpointing a call is MixinExtras' `@Expression`/`@Definition` plus `@At("MIXINEXTRAS:EXPRESSION")`.
- Keep expressions free of constant literals. They are parsed as signed integers and can silently fail to match. Use `?` wildcards for arguments that do not matter and check the value inside the handler.
- Never use `@ModifyConstant` to match a constant by value; a vanilla change can silently disable it. Wrap the call site instead.
- Remember that `@WrapWithCondition` can only target logically void instructions (void method invocations and field assignments). To veto a branch, use `@ModifyExpressionValue` on the value feeding the jump.

Mixin visibility and naming:

| | Accessors | Mixin |
|---|---|---|
| Naming | **Target**Accessor | **Target**Mixin (may include a `Client` prefix if needed) |
| Visibility | public | package-private* |

\* A mixin may be public if a subclass extends a super mixin in a different package.

- Keep mixins small, and prefix injected members with the mod id.
- Register mixins through the project's configured build-time mechanism where available. Do not manually edit generated mixin configuration files if they are generated during the build.
- Client-only mixins must be registered as client mixins, not common mixins.
- Keep client-only mixins in the client source set and common mixins in the appropriate shared source package.

## Documentation

- Every class in the public API should carry a Javadoc comment explaining its purpose and referencing related classes.
- Example code in the primary class of any major feature should outline usage as pseudocode with a checklist of the process, written for developers who know Java and the basics of the Minecraft codebase.
- A brief description belongs in the first paragraph. Further paragraphs should be separated by blank lines and start with `<p>`.
- Method Javadocs follow after another blank line, with the appropriate `@param`, `@return` and `@throws` tags. All accessible members should be described.
- Good documentation does not only explain what something is, but, as appropriate, why it exists, the intended use cases, what it is not suitable for and semantics to keep in mind.
- Tricky implementation details deserve comments.
- Direct references to classes or members should use `@link` or `@linkplain` (fully qualified when the class is not imported); unspecific further reading may use `@see`.
- Deprecated elements should describe the replacement in Javadoc `@deprecated`, with the tag last.

## Code formatting

Formatting should be consistent with the rest of the codebase:

- 4 spaces per indentation level, 8 spaces for continued lines.
- Blank line between block statements within the same indentation level (unless adjacent to `if`, `else`, `do`, etc.).
- No blank lines at the start or end of a block: no blank line after `{` or before `}`.
- Blank line after input (parameter) validation, if present.
- New line after `{` unless empty (`{}` or `{ }`), never before.
- Line length usually below 120 columns, sometimes more if beneficial for readability.
- Single space after `if`, `for`, `do`, `break` unless followed by `;`.
- No space after `(` or before `)`.
- Statements should use the block form except for single-line `if` statements with a short condition and nothing else.
- Ternary operator use only within a single line total.

Style guidelines (less strict, but generally obey them):

- No redundant static access qualifiers: inside `ClassHere`, call `staticThing()`, not `ClassHere.staticThing()`.
- The `this` qualifier is optional; use it to avoid shadowing, and stay consistent with the class you are editing.

## Testing

Verify your changes before submitting:

- Run the game in the development environment for each affected version and loader, for example `./gradlew :1.21.1-fabric:runClient`.
- `./gradlew buildAll` must pass; CI should run it on every pull request.
- Test rendering at different window sizes and GUI scales.
- Test resource reloads and window/framebuffer recreation when the change affects graphics resources.
- Test input capture and focus behavior when the change affects input handling.
- Test style changes with both default and customized themes.
- If something can be checked automatically, prefer an automatically failing check (for example, an `AssertionError` explaining what condition was not met) over a manual one.

Dedicated-server testing is not applicable because Assembler Core is a client-side mod.

## Adding a new Minecraft version or loader

1. **`settings.gradle.kts`:** add the new Minecraft version and loader combination using the project's existing `stonecutter` configuration. This creates the corresponding `versions/<mc>-<loader>` subproject and applies the appropriate loader build script.
2. **`stonecutter.properties.toml`:** add the version-specific section for Minecraft metadata, such as release and pack format, and the loader/version section for compatibility ranges and dependencies.
3. **Build configuration:** check whether the new version or loader requires changes to the relevant `build.<loader>.gradle.kts` file, dependency versions, Java toolchain or resource processing.
4. **Version differences:** inspect changes to Minecraft's rendering, GUI, input and resource APIs. Add Stonecutter swaps or compatibility implementations where appropriate.
5. **Loader integration:** implement or update the client entrypoint and loader-specific event or rendering hooks.
6. **Mixins:** verify that mixin targets and injection points still exist and behave as expected. Update version-specific targets rather than weakening injection requirements unnecessarily.
7. **Build and test:** run the new subproject's build task, then launch the client and verify rendering, input, styling and resource lifecycle behavior.

For example:

```sh
./gradlew :1.x.y-fabric:build
./gradlew :1.x.y-fabric:runClient
```

Do not consider a new version or loader supported merely because it compiles. Verify the actual in-game integration.

## Checklist before submitting a pull request

- `./gradlew buildAll` passes.
- You tested in the development environment for every affected version and loader combination, and described how you tested in the PR body.
- Rendering and input behavior were checked in-game when relevant.
- New code follows the [coding rules](#coding-rules), [mixins](#mixins) and [formatting](#code-formatting) sections.
- The diff is focused: no bulk reformatting of legacy code and no unrelated changes.
