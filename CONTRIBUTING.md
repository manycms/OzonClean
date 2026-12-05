# Contributing

1. Fork the repository and create a feature branch.
2. Keep the extension in `browser/`; avoid adding broad permissions, telemetry or network requests.
3. Add a minimal, anonymized HTML fixture or regression test for behavior changes.
4. Run both test scripts and `python tools/build.py` as described in the README.
5. Update `CHANGELOG.md` and the manifest version for a new extension release, then open a pull request.

For rendering bugs, include the extension version, browser/version, steps to reproduce and the relevant anonymized DOM structure, including the outer wrapper and siblings. Do not include real account data.
