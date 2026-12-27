<p align="center"><img src="docs/assets/banner.png" alt="lambda-clojure-helper.clj: Leiningen plugin for preparing Clojure functions for AWS Lambda" width="880"></p>
<p align="center"><strong>Leiningen plugin for preparing Clojure functions for AWS Lambda</strong></p>
<p align="center"><a href="https://github.com/conao3/lambda-clojure-helper.clj/actions/workflows/test.yml"><img src="https://github.com/conao3/lambda-clojure-helper.clj/actions/workflows/test.yml/badge.svg?branch=master" alt="CI"></a> <a href="LICENSE"><img src="https://img.shields.io/github/license/conao3/lambda-clojure-helper.clj" alt="License"></a> <a href="https://github.com/conao3/lambda-clojure-helper.clj/stargazers"><img src="https://img.shields.io/github/stars/conao3/lambda-clojure-helper.clj?style=flat" alt="GitHub stars"></a></p>
<p align="center"><a href="#quick-start">Quick Start</a> | <a href="#usage">Usage</a> | <a href="#configuration">Configuration</a> | <a href="#license">License</a></p>

> **Deprecation notice:** This project is deprecated. Use `lein-lambda` for active AWS Lambda workflows in Leiningen.

Inspecting and validating AWS Lambda settings stored inside `project.clj` catches configuration errors early before interacting with AWS APIs. `lambda-clojure-helper.clj` provides a `lein lambda` plugin for printing, validating, and dry-running Clojure AWS Lambda configurations, plus querying API Gateway REST APIs into a local cache.

## Quick Start

The published Clojars artifact `com.conao3/lambda-clojure-helper "0.0.2"` fails to load on Leiningen 2.12.0. Install from a local checkout to run the plugin on current Leiningen versions:

```bash
git clone https://github.com/conao3/lambda-clojure-helper.clj.git
cd lambda-clojure-helper.clj/lambda-clojure-helper
lein install
```

Add the plugin to `:plugins` in your target project's `project.clj`:

```clojure
:plugins [[com.conao3/lambda-clojure-helper "0.0.2"]]
```

## Usage

Run subcommands through `lein lambda`:

```bash
lein lambda echo
lein lambda show-config
lein lambda validate-config
lein lambda dryrun
lein lambda deploy
```

| Subcommand | Behavior |
| --- | --- |
| `echo` | Echo input arguments to verify plugin wiring |
| `show-config` | Print the resolved `:lambda` configuration map |
| `validate-config` | Validate the `:lambda` configuration structure |
| `dryrun` | Preview actions without modifying AWS resources |
| `deploy` | List API Gateway REST APIs and cache results in `resources/.cache.edn` (code upload is outside its scope) |

## Configuration

Define a `:lambda` map in `project.clj`:

```clojure
:lambda {:name "my-function"
         :handler "my-app.core/handler"
         :region "ap-northeast-1"}
```

## License

Copyright conao3. Licensed under the [GNU Affero General Public License v3.0](LICENSE).
