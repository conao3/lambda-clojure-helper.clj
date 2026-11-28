<p align="center"><img src="docs/assets/banner.png" alt="lambda-clojure-helper.clj: Leiningen plugin that deploys Clojure functions to AWS Lambda" width="880"></p>

<p align="center"><strong>Leiningen plugin that deploys Clojure functions to AWS Lambda</strong></p>

<p align="center"><a href="https://github.com/conao3/lambda-clojure-helper.clj/actions/workflows/test.yml"><img src="https://github.com/conao3/lambda-clojure-helper.clj/actions/workflows/test.yml/badge.svg?branch=master" alt="CI"></a> <a href="LICENSE"><img src="https://img.shields.io/github/license/conao3/lambda-clojure-helper.clj" alt="License"></a> <a href="https://github.com/conao3/lambda-clojure-helper.clj/stargazers"><img src="https://img.shields.io/github/stars/conao3/lambda-clojure-helper.clj?style=flat" alt="GitHub stars"></a></p>

<p align="center"><a href="#installation">Installation</a> | <a href="#usage">Usage</a> | <a href="#configuration">Configuration</a> | <a href="#license">License</a></p>

<h1>lambda-clojure-helper.clj</h1>

A Leiningen plugin for deploying Clojure functions to AWS Lambda.

## Deprecation Notice

This project is deprecated. The functionality provided here overlaps significantly with [lein-lambda](https://github.com/paulbutcher/lein-lambda), which offers a more comprehensive and actively maintained solution for AWS Lambda deployment. Users are encouraged to migrate to that project.

## Overview

lambda-clojure-helper was designed to simplify the deployment workflow for Clojure applications targeting AWS Lambda. It provides a command-line interface through Leiningen for managing Lambda function deployments.

### Features

- Deploy Clojure functions to AWS Lambda
- Configuration-based deployment workflow
- Integration with AWS CLI tooling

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

Run `lein lambda` without an action to print the usage. Leiningen handles `-h` and `--help` itself and prints the docstring of the task.

### Available Actions

| Action | Description |
|--------|-------------|
| `echo` | System command execution test |
| `show-config` | Display current configuration |
| `dryrun` | Preview deployment without executing |
| `deploy` | Deploy functions to AWS Lambda |

### Options

| Option | Description |
|--------|-------------|
| `-v, --verbose` | Show debug messages |
| `-h, --help` | Display help information |

## Configuration

Create a configuration file at `resources/lambda-clojure-helper-config.edn` to define your deployment settings.

## Requirements

- Leiningen
- AWS CLI configured with appropriate credentials
- Clojure 1.9.0 or later

## License

Copyright 2019 conao3

This program is available under the GNU Affero General Public License version 3 or later. See the [AGPL-3.0 License](https://www.gnu.org/licenses/agpl-3.0.html) for details.
