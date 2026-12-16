# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

----

## [Unreleased]

### Added

- `src/main/bx/handlers/` convention for routed handlers, with a flat (`Products.bx`) and a nested (`api/Test.bx`) example.
- `generateManifest` Gradle task, which scans `handlers/` and generates `manifest.json` so the runtime never scans the filesystem for routable handlers at cold start. Wired into `test`, `runFunction`, and `buildLambdaZip` so it can never silently drift out of date.

### Changed

- Bumped `boxlangVersion` to 1.18.0, which includes a security fix restricting URI-routing and `x-bx-function` header dispatch to registered handlers only (previously, any root-level `.bx` file and any of its public methods, including `Application.bx`'s lifecycle callbacks, could be reached this way).
- Rewrote the "How Routing Works" section to document the `handlers/` convention (the previous docs described routing to any root-level `.bx` file, which is no longer supported).

### Fixed

- `boxlangVersion` pointed at `1.17.6`, which is not published for the Google Functions runtime, so a fresh clone failed to resolve its dependency. It now targets the latest published runtime, `1.19.0`.
- `workbench/deploy.sh` deploys whichever ZIP the build produced, the `-snapshot` ZIP from a plain build or the release ZIP from `BRANCH=main`, and the readme now documents both. Previously the `gcloud` command hard-coded the release file name, so a default build could not be deployed without setting `BRANCH=main` or editing the command.

* First release
