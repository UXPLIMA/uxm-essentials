# Development

Every UXM plugin is built, tested and released the same way.

## Build

Java 25 and the Gradle wrapper are all a build needs; the wrapper fetches the rest.

| Command | What it does |
|---|---|
| `./gradlew build` | Format check, Error Prone, NullAway, tests and jar verification. The jar is in `build/libs/`, or in each module's `build/libs/` for a plugin with several parts. |
| `./gradlew spotlessApply` | Formats the code the way the build checks it. |
| `./gradlew test --tests '*Name*'` | Runs one test class. |
| `./gradlew runServer` | Starts a local Paper server with the plugin, where the build has one. |

Tests tagged `real-database` start MySQL, MariaDB and PostgreSQL in containers and need Docker. CI runs them; a
machine without Docker reports them as failed and the rest of the build still says what it should.

## Testing in game

A change a player or an operator sees is checked on a development server with Craftwire: bots run the commands and
click the menus, and the console and its exceptions are read. A production server is never used for this.

## Changes

A change arrives as a pull request with a conventional commit title (`fix(menu): ...`) whose scope is one of the
`scopes` in `.github/workflows/ci.yml`. CI checks the title, the text rules and the build. Pull requests are squash
merged.

## Releases

release-please keeps a release pull request open on `main`. Before it is merged, the notes in its body are rewritten
for operators under Added, Changed, Fixed and Removed. Merging it tags the version, cuts the GitHub release from those
notes and attaches the jar with a `SHA256SUMS` file. Versions stay below 1.0.0 while the configuration format still
changes, and a breaking change bumps the minor.
