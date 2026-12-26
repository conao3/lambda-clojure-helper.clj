# Stage 1 audit

Full review of both project definitions, three source files, two test files and the sample EDN. Six findings await independent review. Public API usage outside this repository is unknown.

## 1. Malformed UTF-8 changes a function name

`lambda-clojure-helper/src/com/conao3/lambda_clojure_helper/core.clj` lines 34-47,150-164

In {:functions [bad<FF>name]}, <FF> denotes one raw byte 0xFF. read-config returns a symbol containing U+FFFD and validate-config reports one valid function with status 0. Check strict decoding and a failing fixture.

## 2. Unused delayed configuration

`lambda-clojure-helper/src/com/conao3/lambda_clojure_helper/core.clj` lines 51-53

No repository code dereferences user-config. CLI actions read files on demand. Check external users of this public var.

## 3. Isolated shell helper chain

`lambda-clojure-helper/src/com/conao3/lambda_clojure_helper/core.clj` lines 99-114

aws-shell-command prefixes aws and forwards to shell-command-json, shell-command and exit. No task calls this chain. check-gateways calls sh directly and propagates status without exiting. All four helpers are public.

## 4. Unreferenced plugin dependencies

`lambda-clojure-helper/project.clj` lines 10-13

Neither project imports the Cognitect AWS API, endpoints, S3 or leinjacker. Check downstream classpath requirements before pruning.

## 5. Sample greeting outside the handler

`sample-project/src/sample_project/core.clj` lines 9-12

Only foo-test (sample-project/test/sample_project/core_test.clj lines 11-13) calls foo. It checks real output. The configured handler is hello-lambda.

## 6. Action names maintained twice

`lambda-clojure-helper/src/com/conao3/lambda_clojure_helper/core.clj` lines 55-60,195-200

The help and validation table and the case dispatch enumerate the same five names. A missing case can leave an accepted action without a handler.

## Exclusions

No unfailable tests, comments restating code or fixed sleeps. The legacy deploy path has documented precedence and test coverage. action-deploy adapts an options map to a path. The Leiningen entry point translates nonzero statuses.
