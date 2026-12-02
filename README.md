# VitraCare Hospital Management System

VitraCare is a Java 21 desktop application for hospital administration. It provides Swing-based workflows for patient, doctor, appointment, medical-record, billing, and payment management. The application can use temporary in-memory demo data or persistent MySQL storage.

## Features

- Administrator sign-in using PBKDF2 password hashing and JDBC authentication
- Patient and doctor create, search, update, and delete workflows
- Appointment scheduling, conflict checks, rescheduling, status updates, sorting, and pagination
- Medical-record creation, search, update, and patient history
- Bill creation and payment recording, including partial payments
- Dashboard metrics, charts, global search, and operational notifications
- Settings for dashboard preferences, database connectivity, and read-only account details
- Demo mode using a shared in-memory store; demo data is temporary and is discarded when the application exits
- MySQL mode for persistent application data

Patient date of birth uses `DD-MM-YYYY`; appointment and medical-record dates use `YYYY-MM-DD`.

## Technology

- Java 21
- Maven
- Java Swing
- MySQL 8.x
- MySQL Connector/J
- JUnit 5

## Requirements

- JDK 21 or later
- Maven 3.9 or later
- MySQL 8.x for persistent mode

Verify the tools are available:

```powershell
java -version
mvn -version
```

## Project layout

```text
.
|-- src/
|   |-- main/java/com/hospital/hms/
|   |   |-- config/       Application environment configuration
|   |   |-- dao/          Data access and demo repositories
|   |   |-- model/        Domain models
|   |   |-- service/      Application services and authentication
|   |   |-- ui/           Swing screens and UI components
|   |   |-- util/         JDBC, password hashing, and validation utilities
|   |   `-- Main.java     Application entry point
|   `-- test/java/        Unit and workflow tests
|-- sql/database.sql      MySQL schema and appointment-index migration
|-- launch-hms.ps1        Local MySQL-mode Windows launcher
|-- run-demo.ps1          Local demo-mode Windows launcher
|-- pom.xml               Maven build and dependency configuration
`-- README.md
```

## Build and test

From the project directory:

```powershell
mvn clean package
mvn test
```

The packaged runnable JAR is created at `target/hospital-management-system-1.0.0.jar`. Build output is generated locally and should not be committed.

## Demo mode

Demo mode uses an in-memory shared data store. Changes are temporary and do not persist to MySQL or survive application exit. Start the packaged application in demo mode with:

```powershell
$previousDemoPassword = [Environment]::GetEnvironmentVariable('HMS_DEMO_PASSWORD', 'Process')
$secureDemoPassword = Read-Host 'Choose a local demo password (input hidden)' -AsSecureString
$passwordPointer = [IntPtr]::Zero
try {
    $passwordPointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secureDemoPassword)
    $env:HMS_DEMO_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($passwordPointer)
    .\run-demo.ps1
}
finally {
    [Environment]::SetEnvironmentVariable('HMS_DEMO_PASSWORD', $previousDemoPassword, 'Process')
    if ($passwordPointer -ne [IntPtr]::Zero) {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($passwordPointer)
    }
    $secureDemoPassword.Dispose()
}
```

Demo mode requires `HMS_DEMO_PASSWORD`; if it is missing, the application explains that local configuration is required rather than falling back to a built-in password. Use username `admin` with the password you entered at the hidden prompt. The demo authentication implementation is intended only for local demonstrations. Do not save the password in source files or use demo mode to protect real data or deploy it as a production authentication method.

## MySQL installation and setup

Install and start MySQL Community Server 8.x separately. MySQL Workbench is optional. The application does not install or start the MySQL service.

1. Connect to your local MySQL server using MySQL Workbench or the MySQL command-line client.
2. Execute [`sql/database.sql`](sql/database.sql) to create the `hospital_management` database and its tables. It also contains a guarded appointment-slot index migration for existing databases. Back up important data and review schema changes before applying this script to an established database.
3. Create or configure a least-privilege application account locally. Do not commit the account password:

   ```sql
   CREATE USER IF NOT EXISTS 'hms_app'@'localhost' IDENTIFIED BY '<choose-a-local-secret>';
   GRANT SELECT, INSERT, UPDATE, DELETE ON hospital_management.* TO 'hms_app'@'localhost';
   ```

4. If this is a new database without an administrator, use the interactive first-admin bootstrap from a regular terminal. It prompts with password echo disabled, inserts only when the `admins` table is empty, and verifies the account through the application authentication service:

   ```powershell
   mvn compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java '-Dexec.mainClass=com.hospital.hms.service.FirstAdminBootstrap'
   ```

## Run in persistent MySQL mode

The Windows launcher configures the local JDBC URL and application user, forces demo mode off, and prompts for the MySQL application password with hidden input. If `HMS_DB_PASSWORD` is already set in the current PowerShell process, it uses that value instead. A prompted value is removed from the process environment after the application exits.

```powershell
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\launch-hms.ps1
```

`launch-hms.ps1` targets `localhost` and sets Connector/J SSL mode to `DISABLED` for local development. This setting is only appropriate for a local development database. Do not use it for a remote database or production; use certificate verification such as `VERIFY_IDENTITY` with a trusted server certificate.

The application reads these process environment variables:

| Variable | Purpose |
| --- | --- |
| `HMS_DB_URL` | JDBC URL; default is the local `hospital_management` database |
| `HMS_DB_USER` | MySQL application account; default is `hms_app` |
| `HMS_DB_PASSWORD` | MySQL application password; provide locally and never commit it |
| `HMS_DB_SSL_MODE` | Connector/J TLS mode; defaults to `VERIFY_IDENTITY` outside the local launcher |
| `HMS_DEMO_MODE` | Demo-mode switch; must be `false` for persistent MySQL mode |

Database credentials are not stored in the repository. The launcher asks for a password securely when needed; do not put credentials in scripts, command-line arguments, committed environment files, or public issue reports.

## Security notes

- Never commit database passwords, API keys, access tokens, private keys, local environment files, or real patient records.
- The built-in demo authentication is a local demonstration feature, not production authentication.
- The MySQL development launcher disables TLS only for its fixed localhost connection. Production deployments must configure trusted TLS and appropriate account privileges.
- Do not commit `target/`, generated JARs, local database backups, or the bundled project ZIP archive.

## Contributors

Rishikesh Reddy Kotha-2025A7PS009U
Siddharth Yadav-2025A7PS0173U
Dan John Thomas-2025A7PS0667U
Rakshit Ragavendhar-2025A7PS0123U
Arjun sabi kumar-2025A7PS0216U
Tanzil Ahmed-2024A7PS0179U
