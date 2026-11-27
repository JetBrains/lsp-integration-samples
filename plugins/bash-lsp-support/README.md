# Bash LSP

Bash LSP (`bash.lsp`) connects IntelliJ IDEA to Bash Language Server for completion,
hover documentation, navigation, and diagnostics in `*.sh`, `*.bash`, and the Bash
startup files `.bashrc`, `.bash_profile`, `.bash_login`, `.bash_logout`, and
`.bash_aliases`. The IDE supplies shell syntax highlighting and file icons.
[Upstream Bash Language Server](https://github.com/bash-lsp/bash-language-server)

## Setup

Use IntelliJ IDEA 2026.3 (platform build 263.7307 or later) with the bundled
**Shell Script** and **TextMate Bundles** plugins enabled for highlighting. The
plugin bundles Bash Language Server 5.8.1 and its npm dependencies. On first use,
the IDE downloads its managed Node.js runtime. Automatic setup supports macOS and
Linux project execution hosts on x64 and ARM64.

The plugin runs `node <bundled-server>/node_modules/bash-language-server/out/cli.js start`
from the project directory over standard input and output. In split mode, install
the plugin on the frontend. It deploys the server bundle and downloads the matching
Node.js runtime on the project execution host for the session.

In **Settings | Languages & Frameworks | Language Servers | Bash Language Server**,
you can change file patterns, arguments, environment variables, and initialization
options. Use absolute directories if overriding `PATH` there. For example, set the
initialization options to `{"backgroundAnalysisMaxFiles": 0}` to disable background
file discovery. Install `shellcheck` on the execution host's `PATH` to enable linting.
[Upstream settings](https://github.com/bash-lsp/bash-language-server/blob/dd90f3d2c10ddce889b456a9ac4a1d0f079a9558/server/src/config.ts)

## Build and install

Run with JDK 25 and Node.js 20 or newer with npm on `PATH` from this directory:

```shell
./gradlew buildPlugin verifyPluginStructure
```

The build installs dependencies from `server/package-lock.json` and packages
them with the server's WebAssembly files and third-party notices. Install the ZIP
in `build/distributions/` through **Settings | Plugins | Install Plugin from Disk**.
The project uses IntelliJ Platform Gradle Plugin 2.20.0 and the repository's LSP
template at commit `de1666949dfc78ff0ed1a271ab613e3491fddfd2`.

## Try it in a sandbox IDE

Run `./gradlew runIde` or `./gradlew runIdeSplitMode`. Open a temporary project with
this `greet.sh` file:

```bash
#!/usr/bin/env bash

greeting='Hello'
printf '%s\n' "$greeting"
```

1. Check for shell highlighting and for **Bash Language Server** to show as running
   in the Language Services widget.
2. Invoke Go to Declaration on `greeting` in the `printf` line. It should jump to
   the assignment. Replace `greeting` in the reference with `greet` and invoke
   completion to restore it.
3. Set initialization options to `{"enableSourceErrorDiagnostics": true}` and
   restart the server. Add `source ./missing.sh` and look for the unresolved source
   diagnostic. Remove the line to clear it.
4. Open a second `.bash` file in the same project to reuse the running server.
   Change the file patterns to `greet.sh` in Language Servers settings and
   restart the server. Only `greet.sh` should be attached to the server.
5. To check that the managed runtime is used, set `PATH` in the server settings
   to `/usr/bin:/bin` and restart the server. It should still start. Restore your
   previous setting after the check.
