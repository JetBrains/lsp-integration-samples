# Contributing

Open a pull request to propose a new LSP plugin or update an existing one. The
JetBrains team reviews PRs asynchronously and may accept or decline proposals
for new plugins. Follow the discussion in the PR and update it in response to
review feedback. JetBrains merges accepted contributions and publishes new
plugins and updates to JetBrains Marketplace.

## Plugin requirements

- Always target the latest publicly released stable version of IntelliJ IDEA.
  Check the release before opening the PR, align the Gradle IDE dependency and
  plugin compatibility settings, and update the target if a new stable release
  becomes available during review. [IntelliJ IDEA downloads](https://www.jetbrains.com/idea/download/)
- Support projects on the local file system, in Docker, in WSL2, and in Remote
  Development over SSH. Resolve the language server, runtime, and project paths
  on the host where the project runs. For native binaries, use the build that
  matches that host's OS and architecture. [Server setup and deployment guide](skills/create-lsp-plugin/references/server-setup.md#execution-host-and-remote-support)
- Comply with the license of the language server you use. Before bundling it,
  confirm the license permits redistribution through JetBrains Marketplace.
  Preserve required license text and copyright notices, and credit the server's
  authors in the form and location the license requires.

We recommend bundling all required resources with the plugin binaries where
redistribution permits. Include the language server, runtime, and supporting
files the plugin needs, along with any required license notices. For resources
supplied separately, document the supported versions and how to obtain them on
the project execution host.

## Prepare your change

1. For a new plugin, copy `lsp-plugin-template/` into a new directory under
   `plugins/`. Set the plugin identity and metadata, complete the LSP integration
   and settings, and configure how the server and runtime are supplied. The
   template includes a frontend module for both regular IDE use and split mode.
   For an update, start in the existing plugin's directory. [LSP plugin template](lsp-plugin-template/README.md#customize) · [Existing plugins](README.md#plugin-examples)
2. Update the plugin README with any changed setup instructions and a reproducible
   smoke test. For a new plugin, the repository's Nix workflow shows how to build
   the plugin from its subdirectory and upload the ZIP in GitHub Actions.
   [Sample projects](samples/) · [Example build workflow](.github/workflows/build-nix-plugin.yml)
3. From the plugin directory, run `./gradlew buildPlugin verifyPluginStructure`
   (`gradlew.bat buildPlugin verifyPluginStructure` on Windows). Install the ZIP
   from `build/distributions/` and check that the server starts and a language
   feature works in each required environment. Use `./gradlew runIde` and
   `./gradlew runIdeSplitMode` to develop and debug the integration. Record any
   checks you could not run. [Verification guide](skills/create-lsp-plugin/references/verification.md)
4. Open a PR with the change, the target IDE version and build number, and your
   verification results. Every PR must identify the language server, its origin,
   and how the plugin complies with its license, including when the server is
   unchanged or installed separately. For a new plugin, explain what language
   support it adds.

## Use Codex

We recommend using the Codex agent to scaffold new plugins, make changes to
existing plugins, and run verification. For a new plugin, ask Codex to install
the repository's skill and then invoke it from your repository checkout. The
skill uses the template and existing examples to set up the language server,
package the plugin, and guide IDE verification. [`create-lsp-plugin` skill](skills/create-lsp-plugin/SKILL.md)

```text
Use $skill-installer to install the skill at
https://github.com/JetBrains/lsp-integration-samples/tree/main/skills/create-lsp-plugin
```

```text
Use $create-lsp-plugin to create an IntelliJ IDEA plugin for <language> in
plugins/<name>-lsp-support using <language server>. Follow CONTRIBUTING.md,
target the latest public stable IntelliJ IDEA release, and report which
environment checks you ran.
```

For updates, point Codex to the existing plugin, describe the change and its
expected behavior, and ask it to follow this guide and report the checks it ran.

## Pull request template

Copy this into the PR description.

```markdown
## Change

- Plugin and directory
- What this adds or changes, and why
- Related issue, if applicable

## Language server and license

- Server name and upstream project URL
- Version or commit used, or supported versions for a user-installed server
- Link to the fork or artifact source if it differs from upstream
- License name and link to the license text for the version used
- How the plugin complies with the license, including where required notices and author credits appear

## Target and packaging

- IntelliJ IDEA version and build number
- Bundled resources and any external prerequisites

## Verification

- Gradle commands and results
- Sample project, file to open, and expected language feature

| Environment                 | Result or reason it remains untested |
|-----------------------------|--------------------------------------|
| Local file system           |                                      |
| Docker                      |                                      |
| WSL2                        |                                      |
| Remote Development over SSH |                                      |
```
