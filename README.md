# geocloud-ui-api-tests

UI and API tests for one shared GeoCloud point-cloud asset with two measurements, which opens without a user account.

- **UI** (Playwright): opens the shared asset in metric and in imperial units and checks the Measurements panel.
- **API** (GraphQL via REST Assured): exchanges the sharing code for a signature, then checks the measurement data and the sharing code.

Built with Java 25, JUnit 6, Playwright, REST Assured, Jackson 3, AssertJ and Allure.

## Prerequisites

- JDK 25 or newer (`java -version`)
- No global Maven needed: the Maven Wrapper (`./mvnw`, Maven 3.9.16) downloads it
- Network access to the UAT environment (uat-hxdr.com) and, on first run, to Maven Central and the Playwright browser download

On Windows, use `mvnw.cmd` instead of `./mvnw`.

## Quick start

```bash
./mvnw -v
```

Install the Chromium build Playwright uses (optional: Playwright also downloads it on the first run):

```bash
./mvnw -q exec:java -e -Dexec.mainClass=com.microsoft.playwright.CLI -Dexec.args="install chromium"
```

On Windows PowerShell, quote each `-D` argument:

```powershell
.\mvnw.cmd -q exec:java -e "-Dexec.mainClass=com.microsoft.playwright.CLI" "-Dexec.args=install chromium"
```

On Linux, Chromium may also need system libraries; install them with `install-deps chromium` in place of `install chromium` (requires sudo).

Run everything:

```bash
./mvnw test
```

This runs the 4 acceptance tests: 2 API and 2 UI.

Run one group (tests are tagged `api` or `ui`):

```bash
./mvnw test -Dgroups=api
```

```bash
./mvnw test -Dgroups=ui -Dheadless=false
```

## Configuration

Defaults live in `src/test/resources/config.properties`. Each key can be overridden by a system property (`-Dkey=value`) or an environment variable (upper snake case), in that order of precedence.

| Key | Environment variable | Default | Meaning |
|---|---|---|---|
| `api.graphql.url` | `API_GRAPHQL_URL` | `https://uat-hxdr.com/graphql` | GraphQL endpoint |
| `ui.shared.asset.base.url` | `UI_SHARED_ASSET_BASE_URL` | `https://geocloud.uat-hxdr.com/shared-asset` | Base of the shared-asset URL |
| `asset.grouped.id` | `ASSET_GROUPED_ID` | `8cfba4a4-ab33-4d24-860e-a00ae42c8154` | Grouped asset ID |
| `asset.sharing.code` | `ASSET_SHARING_CODE` | `28ec6378-8f43-4013-9cd7-c7c0ef6cf9f3` | Sharing code |
| `ui.headless` (alias `-Dheadless`) | `UI_HEADLESS` | `true` | Run the browser headless |
| `ui.timeout.navigation.ms` | `UI_TIMEOUT_NAVIGATION_MS` | `60000` | Page load and viewer-ready timeout |
| `ui.timeout.action.ms` | `UI_TIMEOUT_ACTION_MS` | `15000` | Click and other action timeout |
| `ui.timeout.assertion.ms` | `UI_TIMEOUT_ASSERTION_MS` | `15000` | Web-first assertion timeout |

A required value that is blank fails the run immediately with a message naming the key.

Each test also has a 3-minute timeout (`src/test/resources/junit-platform.properties`), so a hung browser fails the test instead of blocking the run.

## Reports and debugging

- **Surefire reports:** `target/surefire-reports/` (JUnit XML and plain text).
- **Failure artifacts (UI):** a full-page `failure.png` and a Playwright `trace.zip` in `target/playwright-artifacts/<TestClass>/<testMethod>/`. The path is logged when a test fails. Only the screenshot is attached to Allure; the trace stays on disk. Open a trace with:

  ```bash
  ./mvnw -q exec:java -e -Dexec.mainClass=com.microsoft.playwright.CLI -Dexec.args="show-trace target/playwright-artifacts/MeasurementsUiTest/metricUnits/trace.zip"
  ```

- **Allure:** results are written to `target/allure-results/` on every run, including the API requests and responses (except the signature request) and the UI steps and failure screenshots. View the report with:

  ```bash
  ./mvnw allure:serve
  ```

  This builds the report, starts a local web server and opens it in your browser; stop it with Ctrl+C. Opening the generated `index.html` directly from disk doesn't work, because browsers block the report's data loading for local files.

  To generate only the static files (into `target/site/allure-maven-plugin/`), for example to publish them from a web server:

  ```bash
  ./mvnw allure:report
  ```

  The first run downloads Allure and its own Node.js into `.allure/` (git-ignored), so no separate install is needed.

## Project structure

```
src/test/java/io/github/jasonvlg/geocloud/
├── common/        TestConfig, Units, Point3D, ExpectedData (single source of expected values)
├── api/
│   ├── client/    GraphQLClient, GraphQLOperation, GraphQLRequest, ApiSpecs, ApiClients, SignatureProvider
│   ├── model/     records mapped from GraphQL responses
│   ├── MeasurementsApiTest
│   └── SharingCodeApiTest
└── ui/
    ├── support/   BrowserExtension (Playwright lifecycle, failure artifacts)
    ├── pages/     SharedAssetPage, MeasurementsPanel
    └── MeasurementsUiTest
src/test/resources/
├── config.properties, junit-platform.properties, allure.properties
└── graphql/       one .graphql file per operation
```

## Design decisions

- **A fresh `BrowserContext` per test**, because the app stores the unit per asset in local storage and that stored unit overrides the URL parameter; a new context starts empty.
- **`ExpectedData` is the single source of expected values**, because the UI and API tests check the same measurements.
- **Page objects expose only actions and locators; every assertion is in the test**, inside Allure steps with fixed names written from the user's perspective ("User opens …", "User sees …"), so a test reads as the user's journey. The steps use Allure's lambda API, so no AspectJ agent is needed.
- **GraphQL results are checked by `__typename`, not by HTTP status**, because the API returns errors with HTTP 200.
- **An explicit Jackson 3 mapper serialises requests and parses responses**, because the result should not depend on which JSON library REST Assured happens to find on the classpath. It ignores fields the records don't model, so a schema that gains fields doesn't break the client.
- **Request specifications per client, no static REST Assured configuration**, because each test class then builds its own clients and shares no mutable state.
- **The signature is kept out of logs and reports**, because it's an Authorization credential: it's fetched fresh per test, the `Authorization` header is masked in logs, and the signature request isn't recorded in Allure.
- **The UI tests assert the exact displayed text** (e.g. `8.7098 m`, `28.5756'`), built from the distance between the points the API test checks, converted with the exact international foot (0.3048 m) and rounded to the UI's 4 decimals, because then one set of points is the only source of truth and no parsing or tolerances are needed.

## Known limitations

- REST Assured adds an `Accept: */*` header that the reference requests don't send.
- UI tests run on Chromium only.
- The tests use shared UAT data, which can change outside our control.
- The sharing code expires on 2027-03-31; after that the tests fail by design. `SharingCodeApiTest` also checks this exact expiry, so it fails if the expiry is changed.
- Playwright traces record the page's network traffic, including the signature request; keep them local.
