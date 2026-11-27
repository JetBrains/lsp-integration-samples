# Package and launch Node.js language servers

Inspect the published package's `package.json`, especially `bin`, `engines.node`, and production
dependencies. Check the tarball for the actual entry point, resources, and native binaries. An npm
package that ships a standalone native executable can use the native server setup.

## Bundle the npm distribution at build time

- **Self-contained tarball.** Resolve the pinned `.tgz` in Gradle, then unpack it with a `Sync` task
  that strips npm's top-level `package/` directory. Tailwind uses an artifact-only Ivy repository
  for the npm registry and resolves the archive lazily. Its tarball includes the bundled code and
  native watcher binaries for its supported hosts. [Tailwind Gradle build](https://github.com/JetBrains/lsp-integration-samples/blob/main/plugins/tailwind-lsp-support/build.gradle.kts) · [Repository configuration](https://github.com/JetBrains/lsp-integration-samples/blob/main/plugins/tailwind-lsp-support/settings.gradle.kts)
- **Tarball with external runtime dependencies.** Pin the server version in a small private
  `server/package.json` and commit `server/package-lock.json`. Copy both manifests into a dedicated
  Gradle build directory and run `npm ci --omit=dev` there. Declare the manifests as task inputs
  and the install directory as its output. Use `--ignore-scripts` if the package and its
  dependencies need no install-time steps. Use `--no-bin-links` if install and launch both work
  without npm's executable shims. Include the installed `node_modules` tree, WebAssembly and other
  runtime assets, and any required third-party notices. Document the build-time Node.js/npm
  prerequisite separately from the IDE-managed runtime download on first use.
  [Bash Gradle build](https://github.com/JetBrains/lsp-integration-samples/blob/main/plugins/bash-lsp-support/build.gradle.kts)

Wire the unpack or install task into `PrepareSandboxTask`, with its output copied to
`<pluginName>/<server-directory>` alongside the plugin's `lib/`. This puts the same layout in the
sandbox and the distribution ZIP. If npm selects native addons for the build host, use artifacts
for the supported execution hosts and check their OS, CPU, and any libc or Node ABI requirements.

## Use the platform-managed Node.js runtime

When automatic provisioning is part of the setup, use the platform manager for servers that run in
the IDE process's execution environment. `withNodeRuntimeEnsured` and `LspNodeRuntimeManager` live
in `com.intellij.platform.lsp.impl.nodeRuntime`. They are internal, experimental APIs in the 2026.3
samples. Check availability and Node version compatibility for the target IDE builds. Retain the
`intellij.platform.lsp.impl` dependency in frontend Gradle and the frontend module descriptor.

In `fileOpened`, check the descriptor's effective file patterns first. Defer to the platform
helper for the download and client restart when the runtime is missing:

```kotlin
if (descriptor.isSupportedFile(file)) {
    withNodeRuntimeEnsured(project) { clientStarter.ensureClientStarted(descriptor) }
}
```

In `createCommandLine`, use `LspNodeRuntimeManager.getInstance().getRuntime()` to look up the ready
runtime. If it is unavailable, throw an actionable `ExecutionException`. Resolve the server
directory relative to the installed plugin, for example with `PluginPathManager.getPluginDistPath`,
and validate the entry point. Prefer `runtime.node` with the absolute bundled JavaScript entry point
and the upstream LSP arguments passed individually. Bash uses `out/cli.js start`. Set the project's
working directory independently of the bundle path. [Bash launch code](https://github.com/JetBrains/lsp-integration-samples/blob/main/plugins/bash-lsp-support/frontend/src/main/kotlin/org/jetbrains/lsp/samples/bash/BashLspServerPackage.kt)

`runtime.applyTo(commandLine)` adds the managed environment and sets `PATH` on the sampled IDE
build. Preserve configured environment overrides and parent-environment behavior. If the server
needs project tools on `PATH`, capture the effective value before `applyTo` and prepend
`runtime.binDir` using the execution host's path separator.

For a launcher that needs `npx`, Tailwind uses the managed `runtime.npx` with
`--no --prefix <bundled-package-directory> <bin-name> --stdio`. `--no` disables installation and
`--prefix` points npm at the bundle. Verify this resolution for the chosen package layout with an
empty npm cache and from a project with its own installation of the server.
[Tailwind launch code](https://github.com/JetBrains/lsp-integration-samples/blob/main/plugins/tailwind-lsp-support/src/main/kotlin/org/jetbrains/lsp/samples/tailwind/TailwindLspServerPackage.kt)

## Resolve paths on the execution host

The sampled `LspNodeRuntimeManager` resolves and installs Node.js on the IDE process's machine.
For a separate execution environment, use the project's EEL descriptor to deploy the full server
distribution and resolve or provision Node.js there. Construct the command with that host's executable,
entry point, working directory, and environment. When automatic backend installation is required
and the target platform has no host-aware managed API, the Bash sample shows how to select the
backend OS/CPU artifact, verify its checksum, and reuse the deployment for the session. Apply that
pattern only for the remote targets in scope. [Bash split-mode deployment](https://github.com/JetBrains/lsp-integration-samples/tree/main/plugins/bash-lsp-support/frontend/src/main/kotlin/org/jetbrains/lsp/samples/bash)
