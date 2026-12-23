# Contributing to NexFusion Patches

Thank you for your interest in contributing to NexFusion Patches!

## Reporting Issues

- Check existing issues before opening a new one.
- Include the target app name, installed version, Android version, LSPosed version, and NexFusion logs.

## Submitting Pull Requests

1. Fork the repository and create a topic branch from `main`.
2. Keep patches compatible with dynamic DexKit fingerprinting and avoid hardcoding obfuscated symbols.
3. Build the bundle with `./gradlew :bundles:nexfusion:assembleBundle` and verify `failed=0` / `partial=0` on a test device.
4. Never commit signing keystores, credentials, or local configuration files.
5. Open a pull request using the repository template.

## Community Standards

All contributors are expected to follow our [Code of Conduct](CODE_OF_CONDUCT.md).
