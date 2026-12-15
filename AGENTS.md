# UXM plugin

This repository is one UXM plugin: a Paper plugin built on uxmLib, shaded into one jar, and in some repositories a
Velocity or Geyser part beside it. What it does is in `README.md`; every command, permission, setting, message, menu
and placeholder is in its manual on docs.uxplima.com. Every UXM plugin repository holds this same file.

## Commands

```sh
./gradlew build                 # format check, Error Prone, NullAway, tests, verifyJar
./gradlew spotlessApply         # format
./gradlew test --tests '*Name*' # one test
./gradlew runServer             # a local Paper server, where the build has one
python ../../.github/tools/check_text.py --plugin .   # the text check CI runs; it prints nothing
```

## Ways to hurt yourself

- **Killing by pattern.** Never kill `java` by name; stop a server with its console or a PID you started.
- **Shading what the server owns.** Adventure, Brigadier and slf4j come from Paper. `verifyJar` fails on them; do
  not exclude the check.
- **Blocking a server thread.** File and database IO goes through the uxmLib `Scheduler` async lane, never a region
  or the global thread. Nothing uses `BukkitScheduler`, so Folia keeps working.
- **Editing a shipped migration.** Files in `src/main/resources/db/migration` run once per database. Add a new
  `V<n>__...sql`; never change one that has shipped.
- **Breaking an operator's files.** A renamed or removed config key, command name or permission is a breaking
  change: `!` in the title and a `BREAKING CHANGE:` footer.
- **Committing state.** Databases, worlds, `run/` and credentials never enter git.

## Invariants

- Dependencies point inward: `bootstrap` wires `adapter`, `adapter` calls `application`, `application` uses
  `domain` and its ports. `domain` and `application` import no Bukkit or Paper type.
- Every package is `@NullMarked`.
- No text a player reads is written in Java: it is a message key with a line in every language file.
- Every command and subcommand name comes from `commands.conf`, so an operator can rename it.
- Code carries no comments, and a comment in a shipped file is at most two lines that say what a value does.
- This file, `CLAUDE.md`, `docs/README.md`, `docs/operations/development.md`,
  `docs/internals/uxm-conventions.md`, `.editorconfig` and `.gitattributes` are synced from `UXPLIMA/.github`.
  Change them there.

## Testing

Tests follow the repository standard: behavior through the public API, fakes for ports, storage on every backend,
no assertion on structure and no test that reads source or comments. In-game behavior is checked with Craftwire on a
development server, never a production one.

## Pull requests

Titles are conventional commits with a scope from the `scopes` list in `.github/workflows/ci.yml`. A change to what
the manual says comes with a pull request to `UXPLIMA/docs`. Before merging a release pull request, rewrite the notes
in its body for operators (Added, Changed, Fixed, Removed): the GitHub release is cut from them.
