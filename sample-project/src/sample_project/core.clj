(ns sample-project.core
  (:gen-class))

(defn hello-lambda [_event]
  {'statusCode 200
   'headers {'content-type "text/plain"}
   'body "hello world"})

(defn foo
  "I don't do a whole lot."
  [x]
  (println x "Hello, World!"))
