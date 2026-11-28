(ns sample-project.core-test
  (:require [clojure.test :refer :all]
            [sample-project.core :refer :all]))

(deftest hello-lambda-test
  (is (= {'statusCode 200
          'headers {'content-type "text/plain"}
          'body "hello world"}
         (hello-lambda {}))))

(deftest foo-test
  (is (= "bar Hello, World!\n"
         (with-out-str (foo "bar")))))
