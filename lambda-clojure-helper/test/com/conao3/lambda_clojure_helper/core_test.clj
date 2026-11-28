(ns com.conao3.lambda-clojure-helper.core-test
  (:require [clojure.string :as string]
            [clojure.test :refer :all]
            [com.conao3.lambda-clojure-helper.core :refer :all]))

(deftest validate-args-test
  (testing "help option exits OK with usage"
    (let [{:keys [exit-message ok?]} (validate-args ["-h"])]
      (is (true? ok?))
      (is (string/includes? exit-message "Usage: lein lambda <actions> [options]"))))
  (testing "each known action is accepted"
    (doseq [action ["echo" "show-config" "dryrun" "deploy"]]
      (is (= {:action action :options {:verbose false}}
             (validate-args [action])))))
  (testing "verbose option is passed to the action"
    (is (= {:action "dryrun" :options {:verbose true}}
           (validate-args ["dryrun" "-v"]))))
  (testing "unknown action exits with usage"
    (let [{:keys [action exit-message ok?]} (validate-args ["unknown"])]
      (is (nil? action))
      (is (nil? ok?))
      (is (string/includes? exit-message "Actions:"))))
  (testing "more than one action exits with usage"
    (is (nil? (:action (validate-args ["echo" "deploy"])))))
  (testing "unknown option exits with errors"
    (let [{:keys [exit-message ok?]} (validate-args ["echo" "--unknown"])]
      (is (nil? ok?))
      (is (string/starts-with? exit-message "The following errors occurred"))
      (is (string/includes? exit-message "--unknown")))))

(deftest usage-test
  (is (= (string/join \newline
                      ["A helper to work Clojure on AWS Lambda"
                       ""
                       "Usage: lein lambda <actions> [options]"
                       ""
                       "Actions:"
                       "  echo            system command execution test"
                       "  show-config     show user-config"
                       "  dryrun          dryrun of deploy"
                       "  deploy          deploy functions"
                       ""
                       "Options:"
                       "SUMMARY"
                       ""
                       "Please refer to the readme for more information."])
         (usage "SUMMARY"))))

(deftest error-msg-test
  (is (= "The following errors occurred while parsing your command:\n\nfoo\nbar"
         (error-msg ["foo" "bar"]))))

(deftest action-dryrun-test
  (is (= "{:verbose false}\n"
         (with-out-str (action-dryrun {:verbose false})))))
