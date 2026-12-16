(ns leiningen.lambda
  (:require [com.conao3.lambda-clojure-helper.core :as helper]
            [leiningen.core.main :as main]))

(defn lambda
  "Show and validate Lambda helper configuration or query AWS API Gateway.
  Run lein lambda without arguments for the action and option list."
  [_project & args]
  (let [status (helper/run-cli args)]
    (when-not (zero? status)
      (main/exit status))))
