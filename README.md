# Chemsbury – Automated Water Filtration Design and Recommendation System

[![Platform](https://img.shields.io/badge/platform-Android-3DDC84?logo=android&logoColor=white)](https://developer.android.com/)
[![Language](https://img.shields.io/badge/language-Java-orange?logo=openjdk&logoColor=white)](https://www.oracle.com/java/)
[![UI](https://img.shields.io/badge/UI-XML-blue?logo=android)](https://developer.android.com/develop/ui/views)
[![OCR](https://img.shields.io/badge/OCR-Google%20ML%20Kit-4285F4?logo=google&logoColor=white)](https://developers.google.com/ml-kit/vision/text-recognition/v2)
[![Networking](https://img.shields.io/badge/API-Retrofit-6DB33F)](https://square.github.io/retrofit/)

Chemsbury is an Android application prototype for analysing water-quality reports and generating rule-based filtration-system recommendations. It combines on-device text recognition, editable parameter extraction, threshold-based assessment, a filtration bill of materials (BOM), and PDF report generation.

> **Project status:** Academic/industry-oriented Android project. The Android client is in this repository. The PHP/MySQL backend required by the authentication endpoints is maintained separately and is not included here. Review the implementation notes and security considerations before deploying this application.

## Contents

- [Overview](#overview)
- [Problem and motivation](#problem-and-motivation)
- [Features and implementation status](#features-and-implementation-status)
- [Architecture](#architecture)
- [Technology stack](#technology-stack)
- [Application roles](#application-roles)
- [Water-analysis workflow](#water-analysis-workflow)
- [OCR implementation](#ocr-implementation)
- [Recommendation methodology](#recommendation-methodology)
- [Screenshots](#screenshots)
- [Project structure](#project-structure)
- [Getting started](#getting-started)
- [Backend and database configuration](#backend-and-database-configuration)
- [API contract](#api-contract)
- [Build and run](#build-and-run)
- [Security considerations](#security-considerations)
- [Known limitations and future work](#known-limitations-and-future-work)
- [Contributors and acknowledgements](#contributors-and-acknowledgements)
- [License](#license)

## Overview

The application lets an engineer select an image of a water-quality report, run OCR on the image, review and correct extracted values, and generate a filtration recommendation. The result screen evaluates selected water parameters against thresholds represented in the source code and builds a suggested treatment sequence with estimated component costs. A PDF summary can be saved to the device.

The current Android implementation uses Google ML Kit Text Recognition, Java parsing logic, a local rule-based recommendation method, SQLite for local report storage and legacy local user/admin data, Retrofit for remote login and registration requests, and Android PdfDocument for PDF generation.

The application should be treated as a decision-support prototype. OCR output must be reviewed, and filtration designs and costs require validation by qualified water-treatment professionals before real-world use.

## Problem and motivation

Water laboratory reports can contain multiple parameters, units, and layouts. Manually transferring these values into a treatment-design workflow can be time-consuming and error-prone.

Chemsbury explores a mobile workflow that helps users digitise values from a report image, review and correct extracted measurements, identify parameters that exceed configured thresholds, generate an initial treatment-train suggestion and indicative BOM, and save a PDF summary.

## Features and implementation status

| Capability | Status in this repository | Implementation notes |
|---|---|---|
| Android splash, registration and login screens | Implemented | Native Java activities and XML layouts |
| Remote login and registration | Client implemented; backend external | Retrofit calls PHP authentication endpoints |
| Role-based navigation | Partially implemented | Client routes based on the role returned by the API |
| Engineer approval | Not verified end-to-end | Legacy SQLite code has pending/approve/reject methods; current remote approval workflow is not included |
| Image selection | Implemented | Selects an image from the device |
| OCR | Implemented | ML Kit Latin text recognizer |
| Water-parameter extraction | Implemented for coded report patterns | Parsing and fallback logic are in UploadActivity; results should be checked |
| Parameter review and correction | Implemented | Editable fields on the result screen |
| Threshold assessment | Implemented | Rule-based checks in ResultActivity |
| Filtration recommendation and BOM | Implemented | Local conditional rules and hardcoded indicative costs |
| Local report persistence | Implemented | SQLite through UserDao |
| Remote report synchronisation/retrieval | Not implemented in this Android client | No report API methods are defined in ApiService |
| PDF generation | Implemented | Android PdfDocument, saved to Downloads |
| Separate end-user (USER) role | Not established | Current role constants explicitly define Admin and Engineer |

## Architecture

The repository contains an Android client and references a separately hosted authentication API. The backend source, MySQL schema, and deployment configuration are not part of this repository.

~~~mermaid
flowchart LR
    subgraph Android["Android application"]
        UI["Java activities + XML UI"]
        OCR["ML Kit text recognition"]
        PARSE["OCR parsing and value correction"]
        RULES["Rule-based analysis and BOM"]
        PDF["Android PdfDocument"]
        LOCAL[("Local SQLite")]
        SESSION["SharedPreferences session"]
        API["Retrofit API client"]
        UI --> OCR --> PARSE --> UI
        UI --> RULES
        RULES --> LOCAL
        RULES --> PDF
        UI --> API
        API --> SESSION
        UI --> LOCAL
    end
    API --> PHP["External PHP REST API"]
    PHP --> MYSQL[("External MySQL database")]
~~~

**Important boundary:** the current Retrofit service exposes login and registration methods only. The admin dashboard and report persistence code shown in this repository use the local SQLite database; they should not be interpreted as a fully integrated remote administration/report-management system.

## Technology stack

| Area | Technology |
|---|---|
| Android development | Android Studio, Android SDK |
| Application language | Java 11 source/target compatibility |
| User interface | Android XML layouts, AndroidX, Material Components |
| OCR | Google ML Kit Text Recognition |
| HTTP client | Retrofit 2, OkHttp |
| JSON conversion | Gson converter |
| Local persistence | SQLite / SQLiteOpenHelper |
| PDF generation | Android PdfDocument |
| Backend integration | PHP REST endpoints (external to this repository) |
| Server database | MySQL (external to this repository) |
| Build system | Gradle Kotlin DSL, Android Gradle Plugin |

## Application roles

The source currently defines these application roles:

- **Admin:** the login response can route an account with the configured administrator role to AdminDashboardActivity. The current dashboard implementation reads local SQLite records and pending users.
- **Engineer:** the login response can route an engineer to DashboardActivity, from which the report-scanning workflow can be started.

A separate USER role is not defined in the current Android role constants. The backend must enforce role assignment and authorisation; hiding or showing an Android screen is not a security boundary.

The local SQLite helper contains legacy user-registration and approval methods. Those methods are not equivalent to a server-side approval workflow and should be reconciled with the external API before production use. There is also a role-label mismatch to resolve: the current network role constant is SUPER_ADMIN, while the legacy SQLite bootstrap and queries use ADMIN.

## Water-analysis workflow

~~~mermaid
flowchart TD
    A["Sign in"] --> B["Engineer dashboard"]
    B --> C["Select report image"]
    C --> D["Run ML Kit OCR"]
    D --> E["Extract text and bounding boxes"]
    E --> F["Parse supported parameter values"]
    F --> G["Review and correct values"]
    G --> H["Compare values with configured thresholds"]
    H --> I["Build filtration stages and indicative BOM"]
    I --> J["Save measurements in local SQLite"]
    I --> K["Generate PDF report"]
~~~

The result screen currently handles turbidity, pH, hardness, TDS, iron, chloride, and nitrate for its visible status checks and recommendation logic. Additional OCR parsing fields are present, but not all extracted fields are used by the result screen.

## OCR implementation

OCR is implemented in UploadActivity.java using:

- InputImage created from the selected bitmap.
- ML Kit TextRecognition with TextRecognizerOptions.DEFAULT_OPTIONS (Latin script).
- Text-block, line, and bounding-box extraction.
- Position-based ordering of OCR lines.
- Parsing and correction helpers for common OCR artefacts, including comma decimal separators, character/digit confusion, and missing decimal points.
- A text-based fallback parser for the coded report layout.

The parser contains report-specific assumptions and parameter ordering. It is not a general-purpose laboratory-report parser. Unsupported layouts, poor image quality, different units, or ambiguous values can produce incorrect or missing measurements. Users must verify every extracted value before generating a recommendation.

## Recommendation methodology

The current recommendation engine is implemented locally in ResultActivity.buildRecommendation(). It compares entered values against constants represented in the source and conditionally adds treatment stages such as:

- Coarse pre-filtration and multi-grade sand filtration.
- Iron removal filtration.
- Activated carbon filtration.
- Water softening when hardness exceeds the configured threshold.
- pH correction when the entered pH is outside the configured range.
- Reverse osmosis when configured TDS, chloride, or nitrate thresholds are exceeded.
- UV disinfection, which is currently included unconditionally.

The code also adds indicative vessel/media descriptions, a nominal design-flow assumption, and hardcoded estimated costs to the BOM.

These outputs are **heuristic estimates**, not a validated engineering design or a quotation. Actual system sizing and treatment selection depend on a complete laboratory analysis, source-water conditions, flow demand, contaminant speciation, process compatibility, local standards, and professional engineering review. The thresholds and standard references in the code should be independently checked against applicable current requirements before operational use.

## Screenshots

Screenshots have not been included in the repository. Add genuine, non-sensitive application screenshots to a directory such as docs/screenshots/ and replace the placeholders below.

| Screen | Screenshot |
|---|---|
| Login | _Screenshot to be added_ |
| Engineer dashboard | _Screenshot to be added_ |
| Report upload and preview | _Screenshot to be added_ |
| OCR result and parameter review | _Screenshot to be added_ |
| Filtration recommendation | _Screenshot to be added_ |
| Generated PDF | _Screenshot to be added_ |
| Admin dashboard | _Screenshot to be added_ |

Do not add screenshots containing real customer reports, personal information, access tokens, or internal server details.

## Project structure

~~~text
ChemsburyApp/
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/example/chemsburyapp/
│       │   │   ├── activity/
│       │   │   │   ├── SplashActivity.java
│       │   │   │   ├── MainActivity.java
│       │   │   │   ├── LoginActivity.java
│       │   │   │   ├── RegistrationActivity.java
│       │   │   │   ├── DashboardActivity.java
│       │   │   │   ├── AdminDashboardActivity.java
│       │   │   │   ├── UploadActivity.java
│       │   │   │   └── ResultActivity.java
│       │   │   ├── database/
│       │   │   │   ├── DatabaseHelper.java
│       │   │   │   └── UserDao.java
│       │   │   ├── model/
│       │   │   │   └── User.java
│       │   │   ├── network/
│       │   │   │   ├── ApiClient.java
│       │   │   │   ├── ApiService.java
│       │   │   │   ├── LoginResponse.java
│       │   │   │   └── RegisterResponse.java
│       │   │   ├── session/
│       │   │   │   └── SessionManager.java
│       │   │   └── utils/
│       │   │       └── Constants.java
│       │   └── res/
│       │       ├── anim/
│       │       ├── drawable/
│       │       ├── layout/
│       │       ├── mipmap-*/
│       │       ├── values/
│       │       └── xml/
│       ├── test/
│       └── androidTest/
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/
├── build.gradle.kts
├── gradle.properties
├── gradlew
├── gradlew.bat
└── settings.gradle.kts
~~~

The PHP API and MySQL database are external dependencies and are not present in this tree.

## Getting started

### Prerequisites

- Android Studio with Android SDK support.
- JDK 17 for the Android Gradle Plugin/tooling environment; application source compatibility is configured for Java 11.
- Android SDK Platform 36, as requested by the app module's compileSdk.
- A physical Android device or emulator running Android 7.0 (API 24) or later.
- Access to a separately deployed PHP/MySQL backend for registration and login.

> **Build-tool compatibility note:** the checked-in root build declares Android Gradle Plugin 8.2.2 and the Gradle wrapper uses Gradle 8.2, while the app module declares compile/target SDK 36. The version catalog separately declares AGP 8.12.3 but is not used by the root plugin declaration. Verify and align the Android Gradle Plugin, Gradle wrapper, JDK, and SDK versions in Android Studio before relying on a clean build. This repository has not been build-verified as part of this documentation change.

### Clone

~~~bash
git clone https://github.com/ajzith/ChemsburyApp.git
cd ChemsburyApp
~~~

Open the project directory in Android Studio and allow Gradle sync to complete. Install any SDK components requested by the IDE.

## Backend and database configuration

The Android project does **not** include the PHP backend or MySQL schema. A backend deployment must provide the authentication endpoints described below and its own secure database configuration.

Before running the app against a backend:

1. Deploy the PHP API on a server you control.
2. Configure the API to use HTTPS.
3. Configure the backend's database credentials outside the Android source repository (for example, environment variables or server-side secret configuration).
4. Confirm that the API implements the request and response contract below.
5. Configure the Android base URL for the deployment. The current source has a development LAN URL in Constants.java; do not reuse it as a production endpoint. Replace it with the HTTPS API base URL through an appropriately externalised build configuration.
6. Confirm that backend-side password hashing, session/token validation, role checks, input validation, and engineer-approval rules are implemented.

Do not place MySQL credentials, API secrets, administrator passwords, signing keys, or production tokens in the Android app. Values embedded in an APK can be extracted.

### Local storage

The Android client defines a SQLite database named chemsbury.db with users and reports tables. The report table stores email, turbidity, pH, hardness, TDS, iron, chloride, nitrate, and a timestamp. This local database is distinct from the external MySQL database used by the PHP authentication service.

## API contract

The Retrofit interface currently declares two form-URL-encoded POST operations relative to the configured base URL:

| Method | Relative path | Form fields | Response model |
|---|---|---|---|
| POST | auth/login.php | email, password | LoginResponse |
| POST | auth/register.php | full_name, email, password | RegisterResponse |

The login response model expects success, message, token, and a user object containing id, name, email, role, and status. The registration response model exposes success and message.

No report-upload, report-list, report-delete, or admin-approval API method is declared in the current ApiService.

## Build and run

From the repository root:

**Windows**

~~~bat
gradlew.bat assembleDebug
~~~

**macOS/Linux**

~~~bash
./gradlew assembleDebug
~~~

The debug APK, if the build succeeds, is normally generated under:

~~~text
app/build/outputs/apk/debug/
~~~

Alternatively, select the app run configuration in Android Studio and deploy to a connected device or emulator. Runtime login and registration require the separately configured API server.

## Security considerations

This repository has undergone a source-level review, but it should not be considered production-hardened. Address the following before distributing builds or relying on real user data:

- Remove the legacy hardcoded local administrator bootstrap credentials and replace the local authentication path with a secure, server-managed administrator lifecycle.
- Do not store or compare plaintext passwords. Password hashing belongs on the backend using a suitable password-hashing algorithm.
- Disable cleartext HTTP traffic and require HTTPS with valid certificate configuration.
- Remove the embedded development IP and externalise environment-specific API configuration.
- Protect session tokens. Review the use of ordinary SharedPreferences and Android backup behaviour; do not back up authentication secrets. The current dashboard logout handlers navigate to the login screen without clearing SessionManager preferences, while LoginActivity auto-navigates when a session is present; implement and test an actual session-clearing logout before release.
- Enforce authorisation and role checks on the server for every privileged operation.
- Review logs and user-facing errors to ensure they do not expose tokens, personal information, or internal server details.
- Review Git history for credentials before distributing or mirroring the repository. Deleting a secret from the latest version does not remove it from earlier commits. Rotate any credential that has ever been exposed.
- Keep keystores, signing passwords, local configuration, database dumps, real reports, and production data out of Git.
- Have the backend and Android client independently security-tested before production use.

Report samples and OCR logs can contain personal or commercially sensitive information. Use synthetic or redacted test data in public demonstrations.

## Known limitations and future work

The following are recommended improvements, not claims about existing functionality:

- Align remote and local data flows; implement authenticated report APIs and remove the split local/remote administration model.
- Fix logout so it revokes/clears the session and verify that relaunching the app does not silently restore a logged-in state.
- Define and document the intended Admin, Engineer, and User role model consistently across client and backend.
- Implement server-side engineer approval and administrative report management.
- Replace hardcoded endpoint configuration with build variants or secure deployment configuration.
- Require HTTPS and improve token storage and lifecycle management.
- Improve OCR validation, confidence handling, supported report templates, unit normalisation, and user correction feedback.
- Move filtration rules, standards references, and equipment/cost data into a versioned, reviewable configuration or validated service.
- Add automated unit, UI, API-contract, and security tests.
- Add genuine, redacted screenshots and a reproducible backend setup guide.
- Align the Android Gradle Plugin, Gradle wrapper, and SDK versions.

## Contributors and acknowledgements

This project was developed as an academic/industry-oriented project associated with Chemsbury.

Add the verified contributor names, roles, institutional acknowledgements, and any approved company acknowledgements here before release. Confirm that all named contributors and organisations have approved public attribution.

## License

**No license is currently included in this repository.**

Do not assume that public visibility grants permission to reuse, modify, or redistribute the source. Choose a license with the project owner and relevant stakeholders before adding a LICENSE file.
