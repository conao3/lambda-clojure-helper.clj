# CI execution time

One measured opportunity in `.github/workflows/test.yml` lines 38-44.
The sample smoke step can share a JVM with
`lein do lambda, lambda show-config, lambda validate-config, lambda dryrun --verbose`.

| Command after lein | Wall seconds |
| --- | ---: |
| lambda | 5.069524 |
| lambda show-config | 5.213740 |
| lambda validate-config | 5.214566 |
| lambda dryrun --verbose | 5.385620 |
| Separate total | 20.883450 |
| Combined | 7.923115 |
| Local saving | 12.960335 |

One sequential Cloud VM trial with concurrent test activity, excluding queue time.
Each invocation exited 0. Concatenated stdout matched byte for byte and stderr was empty.
The fixture uses the sample resources and only `(defproject sample-project "0.1.0")`.
The launcher is `java -Xms64m -Xmx512m -XX:+TieredCompilation -XX:TieredStopAtLevel=1 -cp '/workspace/lambda-clojure-helper.clj/lambda-clojure-helper/src:/tmp/theo26721/lib/*:/tmp/theo26721/lein.jar' clojure.main -m leiningen.core.main`.
This isolates task startup from plugin installation and dependency resolution.
Confirm against the installed plugin on a hosted runner before changing process isolation.

The two matrix jobs test distinct projects. Only the sample job installs the local plugin.
No duplicate test build, Nix, Cargo, single-job override or source-built tool appears.
There is no explicit Maven cache, PR concurrency cancellation or job timeout.
Savings for these controls depend on download times, superseded runs and hangs.
Keep the local 0.0.2 plugin installation even with dependency caching.
All three action references use release tags. No workflow or lock change is required.
