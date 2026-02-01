# Optimistic Locking Tests

## Test Metrics und Reporting

### JUnit 5 TestReporter

Der Test `shouldHandleConcurrentStockReductions` nutzt JUnit 5's `TestReporter` um berechnete Metriken während des Testlaufs zu erfassen:

- **numberOfThreads**: Anzahl der konkurrierenden Threads
- **reductionPerThread**: Stock-Reduktion pro Thread  
- **successfulOperations**: Anzahl erfolgreicher Operationen
- **failedOperations**: Anzahl fehlgeschlagener Operationen (durch OptimisticLockException)
- **successRate**: Erfolgsrate in Prozent
- **finalStockQuantity**: Endgültiger Lagerbestand
- **finalVersion**: Finale Version der Entity

### Metriken anzeigen

#### 1. Maven Surefire XML Reports

Die Metriken werden in den XML-Reports gespeichert:

```bash
# Test ausführen
mvn test -Dtest=InventoryServiceTest#shouldHandleConcurrentStockReductions

# XML Report anzeigen
cat target/surefire-reports/TEST-de.jotb.databaseplayground.jpa.optimistic_locking.InventoryServiceTest.xml | grep "system-out"
```

#### 2. Mit IntelliJ IDEA

1. Test ausführen (rechtsklick → Run Test)
2. Im Test Results Panel auf den Test klicken
3. Tab "Console" öffnen - dort werden die publishEntry-Werte angezeigt

#### 3. Mit Maven und pretty-print

```bash
mvn test -Dtest=InventoryServiceTest#shouldHandleConcurrentStockReductions 2>&1 | grep -A 1 "timestamp"
```

#### 4. Mit JUnit Console Launcher

```bash
mvn dependency:copy-dependencies
java -jar target/dependency/junit-platform-console-standalone-*.jar \
  --select-method de.jotb.databaseplayground.jpa.optimistic_locking.InventoryServiceTest#shouldHandleConcurrentStockReductions \
  --details tree
```

### Erweiterte Test-Reports mit Allure

Für umfangreichere Test-Reports kann Allure Framework verwendet werden:

```xml
<!-- In pom.xml unter <dependencies> -->
<dependency>
    <groupId>io.qameta.allure</groupId>
    <artifactId>allure-junit5</artifactId>
    <version>2.24.0</version>
    <scope>test</scope>
</dependency>
```

```java
// Im Test mit @Step und @Attachment annotieren
@Step("Concurrent stock reduction with {threadCount} threads")
public void performConcurrentReduction(int threadCount) {
    // ...
}
```

Dann:
```bash
mvn clean test
mvn allure:serve
```

### Beispiel Output

Die TestReporter-Ausgabe könnte so aussehen:

```
timestamp = 2026-02-01T02:57:36.325
numberOfThreads = 10
reductionPerThread = 10
successfulOperations = 10
failedOperations = 0
successRate = 100.00%
finalStockQuantity = 900
finalVersion = 10
```

## Best Practices

1. **TestReporter** für einfache Key-Value Metriken
2. **@ParameterizedTest** mit @ValueSource für multiple Test-Szenarien
3. **Custom Test Extensions** für komplexere Reporting-Anforderungen
4. **Allure Framework** für professionelle Test-Reports mit Diagrammen
