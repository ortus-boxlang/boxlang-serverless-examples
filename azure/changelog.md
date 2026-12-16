# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

----

## [Unreleased]

### Added

- Initial release: BoxLang Azure Functions starter template, structured the same way as `boxlang-starter-aws-lambda` and `boxlang-starter-google-functions`. Includes the `src/main/bx/handlers/` convention with a flat (`Products.bx`) and a nested (`api/Test.bx`) example, a `generateManifest` Gradle task wired into `test`/`azureFunctionsRun`/`azureFunctionsPackage`/`azureFunctionsDeploy`, and the official `com.microsoft.azure.azurefunctions` Gradle plugin for local run/deploy.

### Fixed

- `boxlangVersion` pointed at `1.18.0`, which was never published, so a fresh clone failed to resolve its dependency. It now targets the published `1.1.0` runtime.
- The `/products` and `/api/test` routing tests fell through to `Lambda.bx` because the runtime could not locate the function root under test. The Gradle `test` task now sets `BOXLANG_AZURE_ROOT` to `src/main/bx`.

* First release
