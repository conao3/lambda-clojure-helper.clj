<p align="center"><img src="docs/assets/banner.png" alt="lambda-clojure-helper.clj: Leiningen plugin for preparing Clojure functions for AWS Lambda" width="880"></p>

<p align="center"><strong>Leiningen plugin for preparing Clojure functions for AWS Lambda</strong></p>

<p align="center"><a href="https://github.com/conao3/lambda-clojure-helper.clj/actions/workflows/test.yml"><img src="https://github.com/conao3/lambda-clojure-helper.clj/actions/workflows/test.yml/badge.svg?branch=master" alt="CI"></a> <a href="LICENSE"><img src="https://img.shields.io/github/license/conao3/lambda-clojure-helper.clj" alt="License"></a> <a href="https://github.com/conao3/lambda-clojure-helper.clj/stargazers"><img src="https://img.shields.io/github/stars/conao3/lambda-clojure-helper.clj?style=flat" alt="GitHub stars"></a></p>

<p align="center"><a href="#installation">Installation</a> | <a href="#usage">Usage</a> | <a href="#configuration">Configuration</a> | <a href="#license">License</a></p>

<h1>lambda-clojure-helper.clj</h1>

A Leiningen plugin for inspecting Clojure Lambda configuration. It does not upload function code or provision AWS resources.

## Deprecation Notice

This project is deprecated. The functionality provided here overlaps significantly with [lein-lambda](https://github.com/paulbutcher/lein-lambda), which offers a more comprehensive and actively maintained solution for AWS Lambda deployment. Users are encouraged to migrate to that project.

## Overview

Use the task to inspect and validate the configuration locally, or query existing REST APIs through the AWS CLI.

## Installation

Add the following dependency to your `project.clj`:

```clojure
:plugins [[com.conao3/lambda-clojure-helper "0.0.2"]]
```

The 0.0.2 release on Clojars names the task `lein aws` and fails to load on Leiningen 2.12.0. To use the `lein lambda` task described below, run `lein install` in the `lambda-clojure-helper/` directory. It installs the source of this repository into your local Maven repository as 0.0.2.

## Usage

```bash
lein lambda <action> [options]
```

Run `lein lambda` without an action for the full command list. Leiningen may handle `-h` and `--help` itself and print the task docstring.

### Available Actions

| Action | Description |
|--------|-------------|
| `echo` | Confirm that the task is installed |
| `show-config` | Print the current configuration as EDN |
| `validate-config` | Check function declarations without contacting AWS |
| `dryrun` | Print the options without contacting AWS; read and print the configuration only with `--verbose` |
| `deploy` | List existing API Gateway REST APIs and save the configuration to `resources/.cache.edn` on success; does not deploy functions |

### Options

| Option | Description |
|--------|-------------|
| `-c PATH, --config PATH` | Read configuration from an alternate file, relative to the project directory or by absolute path |
| `-v, --verbose` | Include the configuration in `dryrun` output |
| `-h, --help` | Display help information |

## Configuration

Save one UTF-8 EDN value in `resources/lambda-clojure-helper-config.edn`. For `validate-config`, it must be a map whose `:functions` entry is a non-empty list or vector of unique symbols. Namespaced symbols and extra map keys are allowed.

```clojure
{:functions [hello-lambda my.app/another-lambda]}
```

```bash
lein lambda validate-config
lein lambda show-config --config "resources/staging config.edn"
lein lambda dryrun --verbose --config resources/staging.edn
```

For backward compatibility, `deploy` uses `resources/config.edn` first if that file exists and no explicit path was supplied. Other actions default to `resources/lambda-clojure-helper-config.edn`. If the AWS CLI lookup fails, the existing cache is left alone.

## Requirements

- The source build uses Leiningen 2.12.0 and Java 21 in CI.
- Only `deploy` needs an installed and configured AWS CLI with permission to list API Gateway REST APIs.
- Running `lein test` in `lambda-clojure-helper/` exercises the command logic with offline fixtures and a stubbed AWS CLI.

## License

Copyright 2019 conao3

This program is available under the GNU Affero General Public License version 3 or later. See the [AGPL-3.0 License](https://www.gnu.org/licenses/agpl-3.0.html) for details.
