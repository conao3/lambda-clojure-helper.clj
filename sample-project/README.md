# Sample project

This project contains one example handler and a Lambda helper configuration.

From the repository root, install the plugin from this checkout:

```bash
cd lambda-clojure-helper
lein install
cd ../sample-project
```

Then use the task and run the example's unit tests:

```bash
lein lambda
lein lambda validate-config
lein lambda dryrun --verbose
lein test
```

These commands do not contact AWS. See the [repository README](../README.md) for CLI options and the scope of the legacy `deploy` action.
