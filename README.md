# eForms to PDF Converter

A Java-based tool that bulk-converts IBM FileNet eForms into PDF files using TRAX SQLite database extracts. Designed for migration and archival scenarios where legacy eForms content needs to be preserved in a portable, long-term format.

## Repository

```bash
git clone https://github.com/nicklasala1/eForms_Converter_Code.git
```

## Overview

Many organizations store critical business forms in IBM FileNet's eForms format. When decommissioning or migrating away from FileNet, these forms need to be rendered into a standard format (PDF) for archival, compliance, and continued access. This tool automates that process at scale.

### What It Does

1. Connects to a FileNet Content Engine environment
2. Queries a TRAX SQLite extract to identify all eForms requiring conversion
3. For each form, creates a Form object via the FileNet eForms API
4. Renders the form to PDF using the built-in PDF renderer
5. Tracks progress via checkpoint files, enabling crash recovery and batch resumption

## Architecture

The project is a multi-module Maven build (Java 21):

```
eform-converter-parent/
├── eform-converter-core/     # Conversion engine (headless, CLI-ready)
│   ├── Converter.java        # Main orchestrator / pipeline
│   ├── config/AppConfig.java # Externalized configuration loader
│   ├── source/SourceDocuments.java  # TRAX DB query layer
│   ├── form/FormCreator.java # eForms API form instantiation
│   └── render/PdfRenderer.java      # PDF rendering output
│
├── eform-converter-ui/       # JavaFX desktop application
│   ├── EFormConverterApp.java       # Application entry point
│   ├── view/ConversionRunView.java  # Batch run with progress
│   ├── view/ConfigEditorView.java   # Edit config profiles
│   ├── view/LogMonitorView.java     # Live log tailing
│   ├── view/ReportView.java         # Post-run results
│   ├── view/RetryView.java          # Retry failed conversions
│   └── view/PdfBrowserView.java     # Preview rendered PDFs
│
└── pom.xml                   # Parent POM with dependency management
```

### Key Design Decisions

- **Externalized configuration** -- All environment-specific values (FileNet URIs, credentials, paths) live in a properties file passed at runtime, making the tool portable across client environments.
- **Checkpoint/resume** -- After each successful form conversion the index is written to a checkpoint file. If the process crashes or is stopped, it picks up where it left off.
- **Listener/Control pattern** -- The core engine accepts `ConversionListener` (progress callbacks) and `ConversionControl` (pause/cancel) interfaces, allowing it to be driven by the CLI or the desktop UI without code changes.
- **Profile management** -- The UI supports multiple configuration profiles, making it easy to switch between environments (dev, staging, production object stores).

## Archive (Original Version)

The `archive/` directory contains the original version of the application before it was restructured with AI assistance. This code represents the initial working prototype that was developed manually:

```
archive/
├── Converter/              # Original converter + context setup
├── Eform_To_PDF_Converter/ # Original app entry point and config
├── Renderer/               # Original PDF rendering logic
├── SourceDocumentCollection/  # Original DB query + SQLite parsing
└── com/Eform_To_PDF_Converter/FormCreation/  # Original form creation
```

The archive is preserved for reference so reviewers can compare the before-and-after of the AI-assisted refactoring -- demonstrating how the project evolved from a single-package prototype into a structured, testable, multi-module application with a desktop UI.

## How It Works

```
┌──────────────┐     ┌──────────────┐     ┌──────────────┐     ┌──────────────┐
│  TRAX SQLite │────▶│ SourceDocs   │────▶│ FormCreator  │────▶│ PdfRenderer  │
│  (extract)   │     │ (query GUIDs)│     │ (eForms API) │     │ (write PDF)  │
└──────────────┘     └──────────────┘     └──────────────┘     └──────────────┘
                                                                       │
                                                                       ▼
                                                               Output Directory
                                                               (PDFs + logs)
```

1. **Configuration** -- Load `application.properties` specifying paths, FileNet connection details, and object store GUID mappings.
2. **Authentication** -- Establish a FileNet CE connection and push an authenticated subject.
3. **Source Query** -- Query the TRAX SQLite database for all form GUIDs and metadata.
4. **Batch Loop** -- Iterate over each form record:
   - Create a `Form` object from the GUID via the eForms API
   - Render the form to a PDF file in the configured output directory
   - Write a checkpoint after each success
5. **Reporting** -- Produce a `RunReport` summarizing successes, failures, and duration.

## Usage

### Prerequisites

- Java 21+
- Maven 3.8+
- Access to a FileNet CE environment with eForms integration installed
- A TRAX SQLite extract containing the source form records
- FileNet client JARs (placed in the classpath or local Maven repository)

### Build

```bash
mvn clean package
```

### Run (CLI)

```bash
java -jar eform-converter-core/target/eform-converter-core-1.0.0-SNAPSHOT.jar /path/to/application.properties
```

### Run (Desktop UI)

```bash
java -jar eform-converter-ui/target/eform-converter-ui-1.0.0-SNAPSHOT.jar
```

The desktop UI provides:
- Configuration profile editing
- Start / pause / cancel controls for batch runs
- Real-time progress tracking and log monitoring
- Post-run reports with success/failure breakdown
- PDF preview of converted output
- Retry failed conversions individually

## Configuration

Copy `eform-converter-core/src/main/resources/application.properties` and fill in values for your environment. Key sections:

| Section | Properties | Purpose |
|---------|-----------|---------|
| File Paths | `base.path`, `config.folder`, `input.folder`, `export.target.folder` | Locate inputs and outputs |
| FileNet Connection | `filenet.ce.uri`, `filenet.domain.name` | Connect to Content Engine |
| Credentials | `filenet.username`, `filenet.password` | Service account auth |
| Database | `sqlite.db.file`, `jdbc.driver.class` | TRAX extract location |
| Object Store Map | `object.store.guid.<Name>=<GUID>` | Map store names to GUIDs |

## Client Deployment Guide

This tool is designed to be deployed on-site at a client running IBM FileNet with eForms:

1. **Environment Setup** -- Install Java 21 on the conversion workstation. Ensure network access to the FileNet CE Web Services endpoint (FNCEWS40MTOM).

2. **Obtain TRAX Extract** -- Export the TRAX SQLite database containing form metadata from the source system.

3. **Configure** -- Copy the template `application.properties`, fill in the client's FileNet connection details, credentials, object store GUIDs, and desired output paths.

4. **Test** -- Use the desktop UI's single-form conversion feature to validate connectivity and rendering before running a full batch.

5. **Batch Run** -- Execute the full conversion. The checkpoint mechanism ensures the process can be stopped and resumed without re-processing completed forms.

6. **Validate Output** -- Use the UI's PDF browser to spot-check rendered output. Review the run report for any failures.

7. **Retry Failures** -- Use the retry view to re-attempt any forms that failed due to transient issues.

## Testing

The project includes a comprehensive test suite (43 tests) covering:

- Configuration loading and validation (`AppConfigTest`)
- Source document querying and GUID extraction (`SourceDocumentsTest`, `SourceDocumentsIntegrationTest`)
- Form creation logic (`FormCreatorTest`)
- PDF rendering (`PdfRendererTest`)
- Checkpoint read/write (`ConverterCheckpointTest`)
- Result and report models (`FormResultTest`, `RunReportTest`)

Run tests:

```bash
mvn test
```

## AI Contributions

This project was developed with significant assistance from **Claude** (Anthropic's AI assistant) using **Claude Code**. The AI contributions include:

### Project Structure and Architecture
- Designed the multi-module Maven project layout separating core engine from UI
- Established the externalized configuration pattern with `AppConfig`
- Architected the `ConversionListener` / `ConversionControl` interfaces enabling headless and UI-driven modes from the same core engine

### Core Conversion Engine
- Implemented the main `Converter` orchestrator with checkpoint/resume support
- Built the `SourceDocuments` layer for querying TRAX SQLite extracts
- Created the `FormCreator` and `PdfRenderer` components
- Designed the `FormResult` / `RunReport` models for structured result tracking

### Desktop UI (JavaFX)
- Built the full JavaFX desktop application with tabbed navigation
- Implemented real-time conversion progress with pause/cancel controls
- Created configuration profile management (save, load, switch environments)
- Added live log tailing, PDF preview, retry workflow, and post-run reporting
- Styled the application with a custom CSS theme

### Test Suite
- Wrote 43 unit and integration tests covering all core modules
- Used JUnit 5 and Mockito for isolated component testing

### Documentation
- Added Javadoc to the `Converter` class documenting the full pipeline flow
- Created this README

All AI-assisted development was performed using Claude Code with the model **Claude Opus 4.6 (1M context)**. Each commit in the git history includes a co-author tag indicating AI involvement.

## License

Internal use -- Perficient, Inc.
