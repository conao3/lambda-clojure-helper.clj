# Stage 2 independent review

Pinned audit `15a28cabd07f079c72efbb4cf4869f635ac77964`

Static review via GitHub API. Cloud session limit prevented JVM reruns. Stage 1 timings are historical.

One finding survived. One was disproved. Four changes were vetoed to protect callers.

## 1. Malformed UTF-8 changes a function name (survived)

`lambda-clojure-helper/src/com/conao3/lambda_clojure_helper/core.clj` lines 34-47,150-164

README requires UTF-8. In read-config, io/reader with an encoding name uses InputStreamReader (Clojure 1.12.8 java/io.clj, inputstream->reader). OpenJDK 21 StreamDecoder constructs the charset decoder with onMalformedInput(REPLACE). In `{:functions [bad<FF>name]}` a single raw FF byte becomes U+FFFD without throwing IOException. EdnReader.java's symbolPat accepts that character inside the token. The second read sees EOF. The resulting one-element vector passes sequential?, seq, every? symbol? and both counts equal one. run-cli returns 0 for validate-config and the Leiningen task sees success. show-config and verbose dryrun also consume the altered value. create-cache can persist it after AWS succeeds.

Use strict UTF-8 decoding at read-config while preserving both arities and local file handling. Write raw bytes for the FF fixture. Expect status 1, a path on stderr, no success output, no AWS call and unchanged cache. Keep valid Unicode including explicitly encoded U+FFFD. Existing fixture uses UTF-8 spit and cannot inject raw FF.

## 2. Unused delayed configuration (vetoed)

`lambda-clojure-helper/src/com/conao3/lambda_clojure_helper/core.clj` lines 51-53

The public user-config delay promises a single load on first dereference. Calling read-config each time has different semantics, as config-loading-test demonstrates by rewriting a file between invocations. The dryrun label is just text. Absence of an internal dereference gives no basis to break external @user-config callers.

## 3. Isolated shell helper chain (vetoed)

`lambda-clojure-helper/src/com/conao3/lambda_clojure_helper/core.clj` lines 99-114

All four helpers are exported. aws-shell-command supplies the executable, shell-command logs and runs arguments, shell-command-json parses keyword keys or calls exit, and exit prints and terminates the JVM. check-gateways returns raw output and propagates failures as exceptions. Substitution could terminate Leiningen or change output. deploy-errors-do-not-replace-cache-test expects status 42 and an intact cache.

## 4. Unreferenced plugin dependencies (vetoed)

`lambda-clojure-helper/project.clj` lines 10-13

No direct imports of Cognitect API, endpoints, S3 or leinjacker appear in the reviewed code. The sample consumes 0.0.2 as both dependency and plugin with AOT enabled. Resources and transitive dependencies can be consumed without imports. The baseline bypassed Leiningen resolution and AOT. It cannot establish classpath compatibility for installed plugins or downstream users. Keep all four.

## 5. Sample greeting outside the handler (vetoed)

`sample-project/src/sample_project/core.clj` lines 9-12

The EDN selects hello-lambda, but sample-project.core/foo is a separate public function. core_test.clj imports it directly and foo-test checks the exact printed line including the newline. Removing it would break a concrete caller and discard a meaningful assertion.

## 6. Action names maintained twice (disproved)

`lambda-clojure-helper/src/com/conao3/lambda_clojure_helper/core.clj` lines 55-60,195-200

The private actions table feeds usage and validate-args. The run-cli case dispatches each of echo, show-config, validate-config, dryrun and deploy to its matching handler. README and validate-args-test agree, and CLI tests exercise all five. There is no current mismatch or measured gain from changing dispatch.

## Additional checks

- Preserve all 21 listed exports, including leiningen.lambda/lambda and both sample functions. Keep legacy deploy precedence and status handling. External callers cannot be ruled out.
- No fixed sleeps or timeout victims in either test namespace. No sleep changes.
- 10wh.md: recomputed exp(mean(log(A/B))) over 12 pairs as 1.4001x, lower 95% endpoint 1.1747x. Reject the set substitution.
- ci-wins.md: 20.883450 s versus 7.923115 s in one reduced fixture trial. test.yml installs the real plugin and runs four separate processes. Shared JVM isolation and failure behavior remain unverified there. No deterministic CI win established. No workflow or action lock change.
