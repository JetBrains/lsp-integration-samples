# Nix LSP

Nix LSP (`nix.lsp`) connects IntelliJ IDEA to
[nixd](https://github.com/nix-community/nixd) for completion, diagnostics,
and navigation in `*.nix` files, including `default.nix` and `flake.nix`.

Syntax highlighting comes from Brian Warsing's MIT-licensed Nix TextMate bundle
at commit `dd8f31226355d9b3644f56703dbb79eb78883ce4`.
[Upstream bundle](https://github.com/brianwarsing/nix.tmbundle)

## Setup

- Use IntelliJ IDEA 2026.3 or newer (platform build 263.7307+).
- Enable the bundled **TextMate Bundles** plugin.
- Install Nix and nixd on the project execution host. The plugin uses your
  installation. On macOS or Linux, see the
  [nixd installation guide](https://github.com/nix-community/nixd/blob/main/nixd/docs/editor-setup.md).
- Make `nixd` available on the execution host's `PATH`, or set `NIXD_PATH` to
  its absolute path in **Settings | Languages & Frameworks | Language Servers |
  Nix (nixd) | Environment variables**. For a Nix profile installation, use
  the expanded path to `~/.nix-profile/bin/nixd`.

The plugin launches `nixd` over standard input and output from the project
directory. It applies file patterns, arguments, environment variables, and
initialization options from the built-in Language Servers settings. To enable
nixpkgs package and option completion, make `<nixpkgs>` resolvable through
`NIX_PATH`. See the
[nixd configuration guide](https://github.com/nix-community/nixd/blob/main/nixd/docs/configuration.md).

## Build and install

With `JAVA_HOME` pointing to JDK 25, run from this directory:

```shell
./gradlew buildPlugin verifyPluginStructure
```

Install the ZIP from `build/distributions/` through **Settings | Plugins |
Install Plugin from Disk**.

The plugin is based on the repository's LSP template at commit
`1d7b5de4c1cba74fbe699cab4e1af676d5bfda74` and uses IntelliJ Platform Gradle
Plugin 2.20.0.

## Try it in a sandbox IDE

Run `./gradlew runIde` or `./gradlew runIdeSplitMode` and open
[`samples/nix`](../../samples/nix) as a project.

1. Open `default.nix` and look for highlighting on the `let` keyword and the
   string literal. Check that **Nix (nixd)** is running in the Language Services
   widget.
2. Invoke Go to Declaration on the reference to `greeting`. It should jump to
   the binding.
3. Replace the reference to `greeting` with `greet` and invoke completion after
   the prefix. Select `greeting` to restore the expression.
4. Change the reference to `greeting` to `missing`. Check for an undefined
   variable diagnostic, then restore the reference to clear it.
5. To check executable lookup, set `NIXD_PATH` to a missing executable and
   restart the server. The startup error should show the settings path. Restore
   the working path and confirm the server starts.
