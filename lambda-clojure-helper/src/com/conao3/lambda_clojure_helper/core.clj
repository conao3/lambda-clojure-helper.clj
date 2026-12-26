(ns com.conao3.lambda-clojure-helper.core
  (:require [clansi.core :refer [style]]
            [clojure.data.json :as json]
            [clojure.edn :as edn]
            [clojure.java.io :as io]
            [clojure.java.shell :refer [sh]]
            [clojure.string :as string]
            [clojure.tools.cli :refer [parse-opts]])
  (:import [java.io IOException PushbackReader]
           [java.nio.file Files])
  (:gen-class))

(def ^:private default-config-path "resources/lambda-clojure-helper-config.edn")
(def ^:private legacy-config-path "resources/config.edn")
(def ^:private cache-path "resources/.cache.edn")

(defn- cli-error
  ([message] (cli-error 1 message nil))
  ([status message cause]
   (ex-info message {::exit-status status} cause)))

(defn- pr-edn-str [value]
  (binding [*print-dup* false
            *print-length* nil
            *print-level* nil
            *print-meta* false
            *print-readably* true]
    (pr-str value)))

(defn read-config
  "Read exactly one EDN value from a UTF-8 configuration file."
  ([] (read-config default-config-path))
  ([path]
   (try
     (with-open [reader (PushbackReader. (Files/newBufferedReader (.toPath (io/file path))))]
       (let [eof (Object.)
             opts {:eof eof}
             read-form (fn []
                         (try
                           (edn/read opts reader)
                           (catch RuntimeException e
                             (throw (cli-error 1 (str "Invalid EDN in configuration: " path) e)))))
             config (read-form)]
         (when (identical? eof config)
           (throw (cli-error (str "Configuration is empty: " path))))
         (when-not (identical? eof (read-form))
           (throw (cli-error (str "Configuration must contain exactly one EDN value: " path))))
         config))
     (catch IOException e
       (throw (cli-error 1 (str "Could not read configuration: " path) e))))))

(def user-config
  "The default configuration, loaded once on first dereference."
  (delay (read-config)))

(def ^:private actions
  [["echo" "Check that the task is installed"]
   ["show-config" "Print the configuration"]
   ["validate-config" "Validate function declarations without contacting AWS"]
   ["dryrun" "Preview options without contacting AWS"]
   ["deploy" "Read API Gateway information and cache the configuration"]])

(def cli-options
  [["-c" "--config PATH" "Read configuration from PATH"
    :validate [#(not (string/blank? %)) "PATH must not be blank"]]
   ["-v" "--verbose" "Show debug messages" :default false]
   ["-h" "--help" "Show this help"]])

(defn usage [options-summary]
  (string/join \newline
               (concat ["A helper to work Clojure on AWS Lambda"
                        ""
                        "Usage: lein lambda <action> [options]"
                        ""
                        "Actions:"]
                       (map (fn [[action description]] (format "  %-17s %s" action description))
                            actions)
                       [""
                        "Options:"
                        options-summary
                        ""
                        "See the README for more information."])))

(defn error-msg [errors]
  (str "The following errors occurred while parsing your command:\n\n"
       (string/join \newline errors)))

(defn validate-args
  "Return the selected action and options, or an exit message and optional success status."
  [args]
  (let [{:keys [options arguments errors summary]} (parse-opts args cli-options)]
    (cond
      (or (:help options) (empty? args)) {:exit-message (usage summary) :ok? true}
      (seq errors) {:exit-message (error-msg errors)}
      (and (= 1 (count arguments))
           (some #{(first arguments)} (map first actions)))
      {:action (first arguments) :options options}
      :else {:exit-message (usage summary)})))

(defn exit [status msg]
  (println msg)
  (System/exit status))

(defn shell-command [& args]
  (println (string/join " " (cons "$" args)))
  (apply sh args))

(defn shell-command-json [& args]
  (let [result (apply shell-command args)]
    (if (zero? (:exit result))
      (json/read-str (:out result) :key-fn keyword)
      (exit (:exit result) (:err result)))))

(defn aws-shell-command [& args]
  (apply shell-command-json (cons "aws" args)))

(defn- check-gateways []
  (let [{:keys [exit out err]}
        (try
          (sh "aws" "apigateway" "get-rest-apis")
          (catch IOException e
            (throw (cli-error 1 "Could not run the AWS CLI. Check that aws is on PATH." e))))]
    (when-not (zero? exit)
      (throw (cli-error exit
                        (str "AWS CLI failed (exit " exit ")."
                             (when-not (string/blank? err) (str "\n" (string/trimr err))))
                        nil)))
    out))

(defn create-cache
  "Read the configuration, look up existing REST APIs, and write the local cache."
  ([] (create-cache nil))
  ([path]
   (let [config (read-config (or path
                                (if (.exists (io/file legacy-config-path))
                                  legacy-config-path
                                  default-config-path)))
         out (check-gateways)]
     (try
       (spit cache-path (pr-edn-str config) :encoding "UTF-8")
       (catch IOException e
         (throw (cli-error 1 (str "Could not write configuration cache: " cache-path) e))))
     (println out))))

(defn action-echo [_options]
  (println "Lambda-clojure-helper\n"))

(defn action-show-config [{:keys [config]}]
  (println (pr-edn-str (read-config (or config default-config-path)))))

(defn- function-declarations [path]
  (let [config (read-config path)
        functions (:functions config)]
    (cond
      (not (map? config))
      (throw (cli-error (str "Configuration must be a map: " path)))

      (not (and (sequential? functions) (seq functions) (every? symbol? functions)))
      (throw (cli-error (str "Configuration :functions must be a non-empty list or vector of symbols: "
                             path)))

      (not= (count functions) (count (distinct functions)))
      (throw (cli-error (str "Configuration :functions contains duplicate symbols: " path)))

      :else functions)))

(defn action-validate-config [{:keys [config]}]
  (let [path (or config default-config-path)
        functions (function-declarations path)]
    (println (format "Configuration is valid: %s (%d function%s)."
                     path (count functions) (if (= 1 (count functions)) "" "s")))))

(defn action-dryrun [{:keys [verbose], :as options}]
  (when verbose
    (let [config (read-config (or (:config options) default-config-path))]
      (print (style "user-config: " :green))
      (println (pr-edn-str config))))
  (println options))

(defn action-deploy [{:keys [config]}]
  (create-cache config))

(defn- print-error [message]
  (binding [*out* *err*]
    (println message)))

(defn run-cli
  "Run a command and return its status without exiting the JVM."
  [args]
  (let [{:keys [action options exit-message ok?]} (validate-args args)]
    (if exit-message
      (if ok?
        (do (println exit-message) 0)
        (do (print-error exit-message) 1))
      (try
        (case action
          "echo" (action-echo options)
          "show-config" (action-show-config options)
          "validate-config" (action-validate-config options)
          "dryrun" (action-dryrun options)
          "deploy" (action-deploy options))
        0
        (catch clojure.lang.ExceptionInfo e
          (if-let [status (::exit-status (ex-data e))]
            (do (print-error (ex-message e)) status)
            (throw e)))))))

(defn -main
  "Run the Lambda helper task from a standalone JVM."
  [& args]
  (let [status (try
                 (run-cli args)
                 (finally
                   (shutdown-agents)))]
    (when-not (zero? status)
      (System/exit status))))
