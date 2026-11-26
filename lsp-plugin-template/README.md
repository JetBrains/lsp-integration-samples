# LSP plugin template

## Overview

This template is a starting point for adding language support to IntelliJ-based IDEs through the
[Language Server Protocol (LSP)](https://microsoft.github.io/language-server-protocol/).

Supply a language server and complete the TODOs to connect it to the IDE and configure its settings.
The modular structure supports both **split mode** and the regular IDE.

See the [existing plugins in this repository](https://github.com/JetBrains/lsp-integration-samples/tree/main/plugins)
for examples.

## Module layout

In split mode, the IDE runs as separate frontend and backend processes.
The plugin's content modules determine where its code is loaded.

- The **root project** configures the IntelliJ Platform dependency and packages the
  `frontend` content module into a single plugin. `runIde` launches a regular IDE.
  `runIdeSplitMode` launches both processes and installs the plugin on the frontend.
- The **`frontend` module** contains the LSP integration and settings provider.
  In split mode, it is installed and loaded in the frontend IDE process.
  In the monolithic IDE, the same module runs locally.

See the [split mode documentation](https://plugins.jetbrains.com/docs/intellij/split-mode-and-remote-development.html) for details.

## Customize

1. Copy this directory and open the copy as a Gradle project with JDK 25.
2. Search for `TODO` and replace the example names:
   - Set the plugin ID, name, vendor, and description in `src/main/resources/META-INF/plugin.xml`.
     Choose an unreserved plugin ID such as `acme.language.lsp`. The verifier rejects
     reserved prefixes such as `com.intellij` and `org.jetbrains`.
   - Rename `org.jetbrains.lsp.samples.template` and the `TemplateLsp*` classes. Update the registrations in
     `frontend/src/main/resources/template.lsp.frontend.xml`.
   - Rename `template.lsp` in `settings.gradle.kts`. Set the content module name in
     `plugin.xml` to `<project-name>.frontend` and rename its XML file to `<project-name>.frontend.xml`.
   - Set the group and version in `build.gradle.kts`.
3. Supply the language server: bundle it with the plugin, download it when needed, or use an existing installation.
   For remote development, make the server executable available on the project execution host.
4. Complete `TemplateLspServerSettingsProvider`: set a stable ID unique among the project's
   LSP servers, a display name, and file patterns. The server ID is independent of the plugin ID.
   Add server arguments or initialization options if needed.
5. Replace the executable placeholder in `TemplateLspServerDescriptor.createCommandLine()`.
   Resolve the executable on the project execution host and report missing prerequisites with
   an actionable `ExecutionException`.
6. Add the file type, highlighting, and icons that the plugin needs.

The provider starts a project-wide client when a file matches the effective file patterns.
The default patterns are empty. The platform's Language Servers settings also apply project
overrides for arguments, environment variables, and initialization options.

## Add editor support

Check which file types and highlighting the target IDE provides for the language. If the
language needs a file type and no grammar is available, a lightweight non-binary `FileType`
can identify the files. Associating an extension with `PLAIN_TEXT` can trigger the IDE's
plain-text reassignment inspection.

### TextMate highlighting

When the language needs a TextMate grammar, verify that the target IDE includes **TextMate
Bundles** (`org.jetbrains.plugins.textmate`). If the IDE already supplies a grammar, reuse its
existing mapping. To contribute a bundle, use a licensed upstream grammar at a recorded revision.
Keep the bundle's metadata, grammar, relevant preferences, and license. Credit the source in the
plugin description and README.

- Add `bundledPlugin("org.jetbrains.plugins.textmate")` to the root Gradle dependencies and
  `<plugin id="org.jetbrains.plugins.textmate"/>` in `plugin.xml` under `<dependencies>`.
- Add `bundledModule("intellij.textmate")` to the frontend Gradle dependencies and
  `<module name="intellij.textmate"/>` to the frontend descriptor's dependencies.
- Register `<textmate.bundleProvider implementation="…"/>` in the frontend descriptor.
  For an extension the IDE does not already associate, add
  `<fileType name="textmate" extensions="example"/>`. Give the extension to the TextMate
  file type so its editor highlighter handles the file.

For a bundle under `bundles/Example.tmbundle`, copy it into the installed plugin's `bundles/`
directory. Import `org.jetbrains.intellij.platform.gradle.tasks.PrepareSandboxTask` in the
root build script and configure its copy task. The distribution ZIP uses this sandbox output.

```kotlin
tasks.withType<PrepareSandboxTask>().configureEach {
    from(layout.projectDirectory.dir("bundles")) {
        into(pluginName.map { "$it/bundles" })
    }
}
```

Implement the provider with the installed directory path. TextMate reads the bundle from disk.

```kotlin
import com.intellij.openapi.application.PluginPathManager
import org.jetbrains.plugins.textmate.api.TextMateBundleProvider

class ExampleTextMateBundleProvider : TextMateBundleProvider {
    override fun getBundles(): List<TextMateBundleProvider.PluginBundle> {
        val path = PluginPathManager.getPluginDistPath(javaClass, "bundles/Example.tmbundle")
            ?: return emptyList()
        return listOf(TextMateBundleProvider.PluginBundle("Example", path))
    }
}
```

### File, Language Services, and plugin icons

- For a custom file icon, put a 16 × 16 SVG in `frontend/src/main/resources/icons/`. Load it with
  `IconLoader` and register a `FileIconProvider` in the frontend descriptor. Return the icon for
  matching files and `null` for directories and other file types. A sibling `_dark.svg` is optional.
- To use the same icon in Language Services, override
  `LspIntegrationProvider.createWidgetItem(lspClient, currentFile)` and return
  `LspClientWidgetItem(lspClient, currentFile, icon)` with the shared icon.
- Put the 40 × 40 plugin logo in `src/main/resources/META-INF/pluginIcon.svg` and use
  `pluginIcon_dark.svg` there for an optional dark variant. Keep the logo legible at its actual
  size and preserve any upstream attribution.

The Nix sample uses these TextMate and icon registrations. [Nix LSP sample](https://github.com/JetBrains/lsp-integration-samples/tree/main/plugins/nix-lsp-support)

## Build and run

The template builds against IntelliJ IDEA 2026.3 (platform build 263.7307+) and
IntelliJ Platform Gradle Plugin 2.20.0. Choose a compatible target in `build.gradle.kts`
when adapting it.

```shell
./gradlew buildPlugin verifyPluginStructure
./gradlew runIde
./gradlew runIdeSplitMode
```

The plugin ZIP is in `build/distributions/`. Use `gradlew.bat` on Windows. Install the ZIP
in a test IDE profile and open a sample file to verify the editor integrations and language
server features you configured.

## Build on GitHub Actions

For a GitHub-hosted plugin, use CI to build the ZIP, verify its structure, and upload it on
pushes and pull requests. To enable the example for a standalone plugin repository, rename
it to `.github/workflows/build-plugin.yml`. Keep the workflow's Java version aligned with
the project's build JDK. [Example workflow](.github/workflows/build-plugin.yml.example)

If the plugin lives in a repository subdirectory, set the build step's `working-directory`,
prefix the artifact path with the plugin directory, and scope the triggers to that directory
and the workflow file. [Nix plugin workflow](https://github.com/JetBrains/lsp-integration-samples/blob/main/.github/workflows/build-nix-plugin.yml)

For general template conventions, see the JetBrains
[plugin template](https://github.com/JetBrains/intellij-platform-plugin-template)
and [modular plugin template](https://github.com/JetBrains/intellij-platform-modular-plugin-template).
