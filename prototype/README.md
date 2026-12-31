# Run FeeWise locally

Install JDK 21 and Apache Maven. Check that `mvn -v` reports Java 21. The first build needs internet access for dependencies. The sample data is included. No database, API key or account is needed.

## Start the dashboard

Run from a terminal. If you already cloned FeeWise, start at the Maven command from the repository root.

```bash
git clone https://github.com/Emillyowino/FeeWise.git
cd FeeWise
mvn clean compile dependency:copy-dependencies -DincludeScope=runtime
```

Windows, including Git Bash

```bash
java -cp "target/classes;target/dependency/*" io.github.emillyowino.feewise.FeeWiseServer
```

macOS or Linux

```bash
java -cp "target/classes:target/dependency/*" io.github.emillyowino.feewise.FeeWiseServer
```

Leave that terminal running. Open [FeeWise](http://127.0.0.1:8080/) on the same computer. Press Ctrl+C in the terminal to stop the server.

## Three checks

1. Select University student. Use 3 transfers and effort 3. Click **Update estimates**. Expect KES 672 in fee savings and KES 336 in net benefit across 216 transactions.
2. Enter 250 and click **Plan payment**. Expect 100 + 100 + 50 and a net benefit of KES 1.
3. Change the transfer limit to 1 and update estimates. The planner should show one transfer and zero savings.

## Tests

Run `mvn test` from the repository root. The comparison against the quadratic implementation may take a little time.

## Benchmark

Run `mvn test-compile`, then use the command for your platform.

Windows

```bash
java -cp "target/test-classes;target/classes" io.github.emillyowino.feewise.OptimizerBenchmark
```

macOS or Linux

```bash
java -cp "target/test-classes:target/classes" io.github.emillyowino.feewise.OptimizerBenchmark
```

## Troubleshooting

- If port 8080 is in use, stop the previous FeeWise server or change PORT in FeeWiseServer.java and rebuild.
- If Gson is missing, repeat the dependency copy command and check the classpath separator for your platform.
- If the browser shows old content, rerun the build, restart the server and refresh the page.
- If local setup is unavailable, see the [demo walkthrough](../demo-video/README.md) and the [sample results](../README.md#what-the-dashboard-shows).
