(ns com.conao3.lambda-clojure-helper.core-test
  (:require [clojure.edn :as edn]
            [clojure.java.io :as io]
            [clojure.java.shell :as shell]
            [clojure.string :as string]
            [clojure.test :refer [deftest is testing]]
            [com.conao3.lambda-clojure-helper.core :as helper])
  (:import [java.io IOException StringWriter]
           [java.nio.file Files]
           [java.nio.file.attribute FileAttribute]))

(defn- with-fixtures [f]
  (let [target (io/file "target")
        _ (.mkdirs target)
        dir (.toFile (Files/createTempDirectory (.toPath target) "lambda-fixtures-"
                                                (make-array FileAttribute 0)))]
    (try
      (f dir)
      (finally
        (doseq [file (reverse (file-seq dir))]
          (io/delete-file file))))))

(defn- fixture [dir name contents]
  (let [file (io/file dir name)]
    (spit file contents :encoding "UTF-8")
    (.getPath file)))

(defn- invoke [& args]
  (let [out (StringWriter.)
        err (StringWriter.)
        status (binding [*out* out *err* err]
                 (helper/run-cli args))]
    {:status status :out (str out) :err (str err)}))

(deftest validate-args-test
  (testing "the bare task and help option succeed"
    (doseq [args [[] ["-h"] ["show-config" "--help"]]]
      (let [{:keys [exit-message ok?]} (helper/validate-args args)]
        (is (true? ok?))
        (is (string/includes? exit-message "Usage: lein lambda <action> [options]"))
        (is (string/includes? exit-message "validate-config")))))
  (testing "each action retains the usual default options"
    (doseq [action ["echo" "show-config" "validate-config" "dryrun" "deploy"]]
      (is (= {:action action :options {:verbose false}}
             (helper/validate-args [action])))))
  (testing "options can precede or follow actions; paths are single arguments"
    (is (= {:action "dryrun" :options {:verbose true :config "my configs/my.edn"}}
           (helper/validate-args ["-c" "my configs/my.edn" "dryrun" "-v"])))
    (is (= "x.edn" (get-in (helper/validate-args ["show-config" "--config=x.edn"])
                          [:options :config]))))
  (testing "invalid actions and options fail"
    (doseq [args [["unknown"] ["echo" "deploy"] ["echo" "--unknown"]
                  ["validate-config" "--config"] ["show-config" "--config" " "]]]
      (let [{:keys [status err out]} (apply invoke args)]
        (is (= 1 status))
        (is (not (string/blank? err)))
        (is (= "" out)))))
  (is (= "The following errors occurred while parsing your command:\n\nfoo\nbar"
         (helper/error-msg ["foo" "bar"]))))

(deftest config-loading-test
  (with-fixtures
    (fn [dir]
      (with-redefs [shell/sh (fn [& _] (throw (AssertionError. "Unexpected shell command")))]
        (testing "configuration is read as UTF-8 EDN and reread on each invocation"
          (let [path (fixture dir "配置 with spaces.edn" "{:functions [example/hello] :label \"雪\"} ; end\n")]
            (is (= {:functions ['example/hello] :label "雪"}
                   (edn/read-string (:out (invoke "show-config" "-c" path)))))
            (spit path "{:functions [another]}" :encoding "UTF-8")
            (is (= {:functions ['another]} (edn/read-string (:out (invoke "show-config" "-c" path)))))))
        (testing "missing files, empty files, invalid EDN, and trailing forms fail neatly"
          (doseq [[path fragment]
                  [[(.getPath (io/file dir "missing.edn")) "Could not read configuration"]
                   [(fixture dir "empty.edn" "; no value\n") "Configuration is empty"]
                   [(fixture dir "bad.edn" "{:functions [run]") "Invalid EDN"]
                   [(fixture dir "trailing.edn" "{} nil") "exactly one EDN value"]
                   [(fixture dir "tagged.edn" "#unknown/tag {}") "Invalid EDN"]]]
            (let [{:keys [status out err]} (invoke "show-config" "--config" path)]
              (is (= 1 status))
              (is (= "" out))
              (is (string/includes? err fragment))
              (is (string/includes? err path)))))
        (testing "non-verbose dryrun needs no config or AWS CLI"
          (is (= "{:verbose false}\n" (:out (invoke "dryrun"))))
          (is (= 0 (:status (invoke "dryrun" "-c" "does-not-exist.edn"))))
          (is (= 1 (:status (invoke "dryrun" "-v" "-c" "does-not-exist.edn"))))
          (let [path (fixture dir "preview.edn" "{:functions [test-run]}")
                {:keys [status out err]} (invoke "dryrun" "-v" "-c" path)]
            (is (= 0 status))
            (is (= "" err))
            (is (string/includes? out "user-config: "))
            (is (string/includes? out "{:functions [test-run]}"))))
        (testing "echo no longer depends on a shell executable"
          (is (= {:status 0 :out "Lambda-clojure-helper\n\n" :err ""} (invoke "echo"))))))))

(deftest config-utf8-test
  (with-fixtures
    (fn [dir]
      (let [path (fixture dir "config.edn" "{:functions [bad\uFFFDname]}")
            cache (fixture dir ".cache.edn" "{}")]
        (is (= [(symbol "bad\uFFFDname")] (:functions (helper/read-config path))))
        (with-open [out (io/output-stream path)]
          (.write out (.getBytes "{:functions [bad" "UTF-8"))
          (.write out 0xff)
          (.write out (.getBytes "name]}" "UTF-8")))
        (with-redefs-fn
          {#'helper/cache-path cache
           #'shell/sh (fn [& _] (throw (AssertionError. "Unexpected shell command")))}
          (fn []
            (doseq [args [["validate-config"] ["show-config"] ["dryrun" "-v"] ["deploy"]]]
              (let [{:keys [status out err]} (apply invoke "-c" path args)]
                (is (= 1 status))
                (is (= "" out))
                (is (string/includes? err path))))
            (is (= "{}" (slurp cache)))))))))

(deftest validate-config-test
  (with-fixtures
    (fn [dir]
      (with-redefs [shell/sh (fn [& _] (throw (AssertionError. "Unexpected shell command")))]
        (doseq [[contents message] [["{:functions [one]}" "(1 function)."]
                                    ["{:functions (one app/two) :extra true}" "(2 functions)."]]]
          (let [path (fixture dir "valid.edn" contents)
                {:keys [status out err]} (invoke "validate-config" "-c" path)]
            (is (= 0 status))
            (is (= "" err))
            (is (string/includes? out message))))
        (doseq [[contents message] [["nil" "must be a map"]
                                    ["{}" "non-empty list or vector of symbols"]
                                    ["{:functions []}" "non-empty list or vector of symbols"]
                                    ["{:functions #{one}}" "non-empty list or vector of symbols"]
                                    ["{:functions [\"not-a-symbol\"]}" "non-empty list or vector of symbols"]
                                    ["{:functions [app/one app/one]}" "duplicate symbols"]]]
          (let [path (fixture dir "invalid.edn" contents)
                {:keys [status out err]} (invoke "validate-config" "-c" path)]
            (is (= 1 status))
            (is (= "" out))
            (is (string/includes? err message))
            (is (string/includes? err path))))))))

(deftest deploy-uses-legacy-and-default-config-test
  (with-fixtures
    (fn [dir]
      (let [cache (.getPath (io/file dir ".cache.edn"))
            legacy (fixture dir "config.edn" "{:functions [legacy]}")
            default (fixture dir "lambda-clojure-helper-config.edn" "{:functions [default]}")
            custom (fixture dir "custom.edn" "{:functions [custom]}")
            calls (atom [])]
        (with-redefs-fn
          {#'helper/cache-path cache
           #'helper/default-config-path default
           #'helper/legacy-config-path legacy
           #'shell/sh (fn [& args]
                        (swap! calls conj (vec args))
                        {:exit 0 :out "{\"items\":[]}" :err ""})}
          (fn []
            (is (= 0 (:status (invoke "deploy"))))
            (is (= {:functions ['legacy]} (edn/read-string (slurp cache))))
            (io/delete-file legacy)
            (is (= 0 (:status (invoke "deploy"))))
            (is (= {:functions ['default]} (edn/read-string (slurp cache))))
            (is (= 0 (:status (invoke "deploy" "-c" custom))))
            (is (= {:functions ['custom]} (edn/read-string (slurp cache))))
            (is (= (repeat 3 ["aws" "apigateway" "get-rest-apis"]) @calls))))))))

(deftest deploy-errors-do-not-replace-cache-test
  (with-fixtures
    (fn [dir]
      (let [cache (fixture dir ".cache.edn" "{:functions [previous]}")
            config (fixture dir "config.edn" "{:functions [next]}")
            cases [[(fn [& _] {:exit 42 :out "ignored" :err "fixture command failure\n"})
                    42 "AWS CLI failed (exit 42).\nfixture command failure"]
                   [(fn [& _] (throw (IOException. "missing test executable")))
                    1 "Could not run the AWS CLI"]]]
        (doseq [[runner code message] cases]
          (with-redefs-fn
            {#'helper/cache-path cache #'shell/sh runner}
            (fn []
              (let [{:keys [status out err]} (invoke "deploy" "--config" config)]
                (is (= code status))
                (is (= "" out))
                (is (string/includes? err message))
                (is (= {:functions ['previous]} (edn/read-string (slurp cache))))))))
        (with-redefs [shell/sh (fn [& _] (throw (AssertionError. "Unexpected shell command")))]
          (is (= 1 (:status (invoke "deploy" "-c" (str config ".does-not-exist"))))))
        (with-redefs-fn
          {#'helper/cache-path (.getPath (io/file dir "missing-parent" ".cache.edn"))
           #'shell/sh (constantly {:exit 0 :out "ignored" :err ""})}
          (fn []
            (is (string/includes? (:err (invoke "deploy" "-c" config))
                                  "Could not write configuration cache"))))))))

(deftest edn-serialization-ignores-printer-limits-test
  (with-fixtures
    (fn [dir]
      (let [expected {:functions ['a 'b 'c 'd] :nested {:deep {:keys [1 2 3]}}}
            expected-str (pr-str expected)
            path (fixture dir "large.edn" expected-str)
            cache (.getPath (io/file dir ".cache.edn"))]
        (binding [*print-length* 1
                  *print-level* 1
                  *print-readably* false]
          (is (= expected (edn/read-string (:out (invoke "show-config" "-c" path)))))
          (let [{:keys [status out]} (invoke "dryrun" "-v" "-c" path)]
            (is (= 0 status))
            (is (string/includes? out expected-str)))
          (with-redefs-fn
            {#'helper/cache-path cache
             #'shell/sh (constantly {:exit 0 :out "{\"items\":[]}" :err ""})}
            (fn []
              (is (= 0 (:status (invoke "deploy" "-c" path))))
              (is (= expected (edn/read-string (slurp cache)))))))))))

(deftest read-config-rejects-url-strings-test
  (with-fixtures
    (fn [dir]
      (let [path (fixture dir "local.edn" "{:functions [local-fn]}")
            url-str (.toString (.toURL (io/file path)))
            {:keys [status out err]} (invoke "show-config" "-c" url-str)]
        (is (= 1 status))
        (is (= "" out))
        (is (string/includes? err "Could not read configuration"))))))

(deftest main-shuts-down-agents-test
  (let [shutdown-called (atom 0)]
    (with-redefs [helper/run-cli (constantly 0)
                  shutdown-agents (fn [] (swap! shutdown-called inc))]
      (helper/-main "echo")
      (is (= 1 @shutdown-called)))))
