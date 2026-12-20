# Day 11 – JaCoCo Code Coverage and Quality Gate

## 1. Introduction

Code coverage is a software testing metric that measures how much of an application's source code is executed during automated tests.

JaCoCo (Java Code Coverage) is the code coverage tool integrated into the Insurance Policy Management System.

It works with Maven to collect coverage information, generate reports, and enforce minimum coverage requirements.

The objective of this implementation is to ensure that the project's automated tests maintain a minimum line coverage of 90%.

## 2. What Is Code Coverage?

Code coverage helps developers understand which parts of the application are exercised by automated tests.

It does not prove that the application is defect-free or that every test assertion is correct.

However, it helps identify untested code and areas where additional test cases may be valuable.

### Benefits

- Identifies untested application code.
- Helps evaluate automated testing completeness.
- Highlights areas that may need additional test cases.
- Supports consistent quality validation.
- Provides measurable testing information.

## 3. JaCoCo Overview

JaCoCo is a Java code coverage library that collects execution information from Java applications.

It integrates with Maven through the JaCoCo Maven Plugin.

The project uses:

| Component | Configuration |
|---|---|
| Tool | JaCoCo |
| Maven plugin | `jacoco-maven-plugin` |
| Version | 0.8.13 |
| Coverage metric | Line coverage |
| Minimum threshold | 90% |
| Report format | HTML and XML |
| Quality gate | Maven `check` goal |

## 4. JaCoCo Architecture

The JaCoCo integration follows this execution sequence:

```text id="3w3t2r"
Maven Build
    |
    v
JaCoCo prepare-agent
    |
    v
Attach JaCoCo Java Agent
    |
    v
Execute Automated Tests
    |
    v
Collect Execution Data
    |
    v
jacoco.exec
    |
    +-----------------------+
    |                       |
    v                       v
JaCoCo Report          JaCoCo Check
    |                       |
    v                       v
HTML / XML Report      90% Coverage Rule
    |                       |
    v                       v
Developer Review       Pass / Fail
```

## 5. JaCoCo Maven Configuration

The JaCoCo plugin is configured inside the `build/plugins` section of `pom.xml`.

The project configuration is:

```xml
<!-- JaCoCo Code Coverage and Quality Gate -->
<plugin>
    <groupId>org.jacoco</groupId>
    <artifactId>jacoco-maven-plugin</artifactId>
    <version>0.8.13</version>
    <executions>
        <!-- Attach JaCoCo Agent Before Tests -->
        <execution>
            <goals>
                <goal>prepare-agent</goal>
            </goals>
        </execution>

        <!-- Generate Coverage Report -->
        <execution>
            <id>generate-code-coverage-report</id>
            <phase>verify</phase>
            <goals>
                <goal>report</goal>
            </goals>
        </execution>

        <!-- Enforce Minimum Coverage -->
        <execution>
            <id>enforce-code-coverage</id>
            <phase>verify</phase>
            <goals>
                <goal>check</goal>
            </goals>
            <configuration>
                <rules>
                    <rule>
                        <element>BUNDLE</element>
                        <limits>
                            <limit>
                                <counter>LINE</counter>
                                <value>COVEREDRATIO</value>
                                <minimum>0.90</minimum>
                            </limit>
                        </limits>
                    </rule>
                </rules>
            </configuration>
        </execution>
    </executions>
</plugin>
```

## 6. JaCoCo Maven Goals

The implementation uses three important JaCoCo goals.

### 6.1 prepare-agent

The `prepare-agent` goal attaches the JaCoCo Java agent to the Maven test execution.

It collects code execution information while automated tests run.

The execution data is normally written to:

```text
target/jacoco.exec
```

### 6.2 report

The `report` goal generates code coverage reports using the collected execution data.

It is configured to execute during Maven's `verify` phase.

The generated report is available under:

```text
target/site/jacoco/
```

### 6.3 check

The `check` goal evaluates the configured coverage rules.

It compares the measured coverage with the configured minimum threshold.

If the coverage is below the required threshold, the Maven build fails.

In this project, the check is configured for a minimum line coverage of 90%.

## 7. Understanding Code Coverage Metrics

JaCoCo provides multiple coverage metrics.

### 7.1 Instruction Coverage

Instruction coverage measures the proportion of Java bytecode instructions executed during tests.

It provides a relatively detailed view of executed code.

### 7.2 Line Coverage

Line coverage measures the proportion of executable source lines executed during tests.

Formula:

```text
Line Coverage =
    Covered Lines / Total Lines * 100
```

Example:

```text
Covered Lines = 900
Total Lines   = 1000

Line Coverage = 90%
```

This is the metric enforced by the project's quality gate.

### 7.3 Branch Coverage

Branch coverage measures the execution of conditional branches.

For example:

```java
if (customer.isActive()) {
    processCustomer();
} else {
    rejectCustomer();
}
```

Tests should exercise both the active and inactive paths when both are relevant.

### 7.4 Method Coverage

Method coverage indicates how many methods were executed by tests.

It helps identify methods that are not exercised.

### 7.5 Class Coverage

Class coverage indicates how many classes were executed by tests.

It provides a high-level view of the application's testing coverage.

## 8. Configured Quality Gate

The project enforces the following rule:

```xml
<rule>
    <element>BUNDLE</element>
    <limits>
        <limit>
            <counter>LINE</counter>
            <value>COVEREDRATIO</value>
            <minimum>0.90</minimum>
        </limit>
    </limits>
</rule>
```

### Configuration explanation

| Element | Meaning |
|---|---|
| `BUNDLE` | Evaluates coverage for the complete application bundle |
| `LINE` | Uses line coverage |
| `COVEREDRATIO` | Measures the covered proportion |
| `0.90` | Requires at least 90% coverage |

The threshold is configured directly in `pom.xml`.

### Quality gate behavior

| Measured line coverage | Result |
|---|---|
| 95% | Pass |
| 90% | Pass |
| 89% | Fail |
| 75% | Fail |

The quality gate ensures that the build cannot successfully complete verification when the configured coverage requirement is not met.

## 9. Executing JaCoCo Locally

### Step 1 – Run the complete verification lifecycle

From the project root:

```powershell
.\mvnw.cmd clean verify
```

This command:

1. Cleans previous build output.
2. Compiles application code.
3. Compiles test code.
4. Attaches the JaCoCo agent.
5. Executes automated tests.
6. Generates the coverage report.
7. Evaluates the configured quality gate.

### Step 2 – Verify execution data

Check:

```powershell
Test-Path .\target\jacoco.exec
```

Expected result:

```text
True
```

### Step 3 – Verify the HTML report

Check:

```powershell
Test-Path .\target\site\jacoco\index.html
```

Expected result:

```text
True
```

### Step 4 – Open the HTML report

Run:

```powershell
Start-Process .\target\site\jacoco\index.html
```

The report opens in the default browser.

## 10. Understanding the HTML Report

The JaCoCo HTML report provides a summary of coverage at different levels.

### Package level

Displays coverage information for application packages.

### Class level

Displays coverage information for individual Java classes.

### Method level

Displays coverage information for methods inside a class.

### Source level

Displays coverage information for individual source lines.

The report uses visual indicators to distinguish covered, partially covered, and missed code.

This helps developers identify where additional tests may be required.

## 11. Actual Coverage Results

During the Day 11 implementation, the local JaCoCo report showed approximately:

| Metric | Result |
|---|---:|
| Instruction coverage | Approximately 99% |
| Branch coverage | 100% |
| Line coverage | 99.6% |
| Covered lines | 494 |
| Total lines | 496 |
| Classes analyzed | 28 |

The application startup `main()` method was not directly covered by the existing Spring Boot tests.

This does not necessarily indicate a functional defect. Spring Boot integration tests initialize the application through the test framework rather than directly invoking the application's `main()` method.

Artificial tests should not be added solely to increase coverage without meaningful validation value.

## 12. JaCoCo Integration with GitHub Actions

The GitHub Actions workflow executes:

```bash
./mvnw -B -ntp clean verify
```

The Maven verification lifecycle automatically invokes the configured JaCoCo goals.

The CI execution performs:

```text
GitHub Actions Runner
        |
        v
Maven clean verify
        |
        v
Automated Test Execution
        |
        v
JaCoCo Execution Data
        |
        v
Generate Coverage Report
        |
        v
Execute Coverage Check
        |
        v
Validate 90% Threshold
        |
        +------------------+
        |                  |
        v                  v
      PASS                FAIL
        |                  |
        v                  v
 BUILD SUCCESS        BUILD FAILURE
```

The quality gate is therefore applied locally and in GitHub Actions using the same Maven configuration.

## 13. GitHub Actions Validation Result

The Day 11 GitHub Actions run successfully executed the Maven verification lifecycle.

The final log confirmed:

```text
[INFO] Analyzed bundle 'insurance-policy-service' with 28 classes
[INFO] All coverage checks have been met.
[INFO] BUILD SUCCESS
```

The final execution time reported by Maven was approximately 47 seconds.

This confirms that the hosted CI runner successfully evaluated the configured coverage quality gate.

## 14. Troubleshooting

### Issue 1 – JaCoCo report not generated

Possible causes:

- The `report` goal is not configured.
- Maven did not reach the `verify` phase.
- Tests did not execute.
- JaCoCo execution data was not generated.

Resolution:

```powershell
.\mvnw.cmd clean verify
```

Then verify:

```powershell
Test-Path .\target\jacoco.exec
Test-Path .\target\site\jacoco\index.html
```

### Issue 2 – Coverage quality gate failed

Possible cause:

The measured line coverage is below the configured 90% threshold.

Resolution:

1. Open the JaCoCo HTML report.
2. Identify uncovered packages and classes.
3. Inspect missed methods and lines.
4. Add meaningful automated tests.
5. Run `clean verify` again.

Do not reduce the quality threshold simply to make the build pass.

### Issue 3 – No execution data available

Possible causes:

- JaCoCo agent was not attached.
- Tests did not execute.
- The JaCoCo execution data file was not generated.

Resolution:

Verify that `prepare-agent` is configured and that the Maven test lifecycle executes successfully.

### Issue 4 – Report shows low coverage for startup classes

Some application entry-point methods may not be directly exercised by Spring Boot tests.

Review whether additional tests would provide meaningful validation before changing the code or adding artificial coverage tests.

## 15. Best Practices

1. Use meaningful test cases rather than writing tests solely to increase coverage.
2. Enforce coverage requirements consistently in local and CI builds.
3. Review missed lines and branches.
4. Focus on business-critical application logic.
5. Keep JaCoCo configuration centralized in `pom.xml`.
6. Generate reports as part of the verification lifecycle.
7. Avoid unnecessarily excluding application code from coverage.
8. Treat coverage as one quality indicator, not proof of defect-free software.
9. Review quality gate failures before merging Pull Requests.
10. Keep the configured threshold aligned with project testing objectives.

## 16. Conclusion

JaCoCo provides automated code coverage measurement and quality enforcement for the Insurance Policy Management System.

By integrating `prepare-agent`, `report`, and `check` into Maven's verification lifecycle, the project can measure test coverage and prevent builds from passing when the configured minimum requirement is not achieved.

The 90% minimum line coverage gate is now integrated into both local verification and GitHub Actions CI execution.

This provides a consistent and measurable testing quality standard for future development.