# Biblioteca de casa

Requisitos: JDK 17+ e, no VS Code, o "Extension Pack for Java".

No terminal, dentro desta pasta:

    javac -encoding UTF-8 -d out src/*.java
    java -cp out App

Abra http://localhost:8080. Os dados ficam em biblioteca.tsv.

Testes:

    java -cp out TesteBiblioteca
