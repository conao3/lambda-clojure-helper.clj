(ns sample-project.core-test
  (:require [clojure.test :refer [deftest is]]
            [sample-project.core :refer [foo hello-lambda]]))

(deftest hello-lambda-test
  (is (= {'statusCode 200
          'headers {'content-type "text/plain"}
          'body "hello world"}
         (hello-lambda {}))))

(deftest foo-test
  (is (= "bar Hello, World!\n"
         (with-out-str (foo "bar")))))
