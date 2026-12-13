# Instructions for AI agents

The rules for working on this repository (branches, commits, releases, architecture, strings,
build and test) are in [CLAUDE.md](CLAUDE.md). Read it before making any change and follow it.

The essentials:

- Start every change on a new `feature/<name>`, `fix/<name>` or `chore/<name>` branch from
  `develop`; it reaches `develop` through a pull request. Never commit to `develop` or `master`
  directly.
- Everything about code is in English: code, comments, commits (Conventional Commits), branches,
  pull requests and docs. No `Co-Authored-By` or any AI attribution in commits or pull requests.
- Pull requests are reviewable in one sitting (one topic, about 400 hand-written lines) and fill in
  the template. The owner approves and merges every pull request; AI assistants never do.
- User-visible text goes to string resources in English (`values`), Spanish (`values-es`) and
  Valencian (`values-ca`).
- Keep `compileSdk` and `targetSdk` on the latest stable integer API level without subversions.
- Ask the owner before publishing a release.
