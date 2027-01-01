# Benchmarks JMH

Il modulo è incluso solo con il profilo Maven `benchmarks`. Richiede Java 21 o successivo.

Dalla radice del repository

```sh
./mvnw -Pbenchmarks -pl modmath-benchmarks -am clean package
java -jar modmath-benchmarks/target/modmath-benchmarks.jar -l
java -jar modmath-benchmarks/target/modmath-benchmarks.jar
```

Su Windows usare `mvnw.cmd`. Per uno smoke breve

```sh
java -jar modmath-benchmarks/target/modmath-benchmarks.jar -wi 0 -i 1 -r 100ms -f 1
```

Il confronto CRT misura la validazione di moduli primi distinti e la costruzione del prodotto, con controllo cumulativo e controllo a coppie. I dati vengono preparati fuori dalla misura.

Il benchmark `reduceBig` invoca il metodo interno tramite un method handle. Le matrici deterministiche hanno pivot pari a 1 o 2 durante l'eliminazione. La misura comprende la copia delle righe necessaria perché il metodo modifica la matrice. Il collegamento al metodo privato rende questo benchmark sensibile a modifiche della sua firma.

Per misure confrontabili usare più fork e iterazioni di riscaldamento, per esempio

```sh
java -jar modmath-benchmarks/target/modmath-benchmarks.jar -wi 5 -i 5 -f 3
```

I risultati dipendono da JVM, hardware e carico del sistema.
