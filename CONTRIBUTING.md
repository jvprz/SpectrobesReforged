# Contributing to Spectrobes Reforged

Thanks for helping! Spectrobes Reforged is a free fan project, and bug reports, translation fixes and ideas all make it better.

## Reporting a bug

1. Check the [troubleshooting guide](https://jvprz.github.io/SpectrobesReforged/troubleshooting.html) and the [open issues](https://github.com/jvprz/SpectrobesReforged/issues) first.
2. Open a **Bug report** issue and fill in the template: mod version, NeoForge version, other mods, and the steps to reproduce it.
3. Attach `logs/latest.log`, and the crash report from `crash-reports/` if the game crashed. Use a paste site such as [mclo.gs](https://mclo.gs) for long logs.

Quick questions are often faster on [Discord](https://discord.gg/zCSxWk4CtJ).

## Suggesting a feature

Open a **Feature suggestion** issue, or post it in the `suggestions` forum on Discord. Keep in mind the roadmap: Chapter 1 (awakening) is almost done, and evolution and combat come in later chapters.

## Translations

The mod and the wiki are available in English, Spanish, French, German, Italian and Brazilian Portuguese.

- In-game text: `src/main/resources/assets/spectrobesreforged/lang/*.json`
- Wiki pages: `docs/` (English) and `docs/i18n/<language>/`

Small fixes are welcome as pull requests. For a new language, open an issue first so we can plan it.

## Code

- Java 21 and NeoForge 21.1.219. Run `./gradlew build` before opening a pull request; it compiles and runs the unit tests.
- Keep content data-driven where possible: species, Krawl, fossils and minerals live in JSON.
- Open an issue to discuss bigger changes before writing them.

## Assets

Every model, texture and sound in the mod is original. Please do not submit ripped, traced or sampled assets from the Spectrobes games or any other copyrighted work; they cannot be accepted.

## Licence

By contributing you agree that your contribution is released under the project's [MIT License](LICENSE).
