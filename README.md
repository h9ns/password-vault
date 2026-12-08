# Password Vault

A desktop password manager written in Java with a JavaFX interface. It keeps your logins
(site, username and password) in an encrypted database on your computer, so they are still
there every time the app starts. It also rates how strong each password is, warns about
passwords that are on a list of commonly used passwords, and generates strong random passwords.

## Features

- One master password unlocks the vault. Passwords are encrypted with AES-256-GCM, using a key
  made from the master password with PBKDF2. The master password itself is never stored.
- Logins are saved in a local SQLite database (`vault.db`) and loaded again on every startup.
- Every password is rated weak, fair or strong.
- Passwords on a list of commonly used passwords are always rated weak.
- A generator makes strong random passwords.
- Changing a password keeps the old one in a history, and an old password cannot be used again.
- Passwords used for more than one site are flagged as reused.
- Logins can be searched by site or username.
- The copy button puts a password on the clipboard and clears it again after 20 seconds.

## Design

The class diagram is generated from the code on every build into
`password-vault/target/generated-docs/classes.puml` (PlantUML), so it always matches the code.

| Class | Job |
|---|---|
| `Credential` | One saved login |
| `Vault` | The list of logins; saves every change |
| `VaultStorage` | Reads and writes the encrypted SQLite database |
| `EncryptionService` | Encrypts and decrypts with a key made from the master password |
| `PasswordStrengthChecker` | Rates a password as weak, fair or strong |
| `CommonPasswordList` | The list of commonly used passwords |
| `PasswordGenerator` | Makes strong random passwords |
| `Strength` | Enum: WEAK, FAIR, STRONG |
| `PasswordHistoryEntry` | An earlier password of a login and when it was replaced |
| `ui.App`, `ui.LoginView`, `ui.MainView`, `ui.StrengthMeter` | The JavaFX screens |
| `ui.HistoryDialog` | Shows the password history of a login |

## Running the app

Needs Java 21 or newer and Maven. Run the commands inside the `password-vault` folder.

```
mvn javafx:run
```

Or open `Main.java` in VS Code and click Run. The first time, the app asks you to create a
master password; after that it asks for it to unlock the vault. The vault is saved in `vault.db`
in the folder the app was started from. That file is ignored by git, so it is never committed.

The main window has a search box and a Lock button at the top, the table of saved logins in the
middle, and the login form on the right (with a strength bar, Show, Generate and Save).
Copy password, History and Delete are at the bottom. Select a row to change that login's
password; History shows its earlier passwords.

## Tests and reports

```
mvn verify site
```

`verify` fails the build if instruction coverage is under 80% or branch coverage is under 70%.
The JavaFX classes are left out of the coverage check.

- JavaDoc: `password-vault/target/site/reports/apidocs/index.html`
- JaCoCo coverage: `password-vault/target/site/jacoco/index.html`

The GitHub workflow in `.github/workflows/build.yaml` runs the same build on every push and
uploads both reports as an artifact named `reports`.

## Security notes

This is a class project, not an audited product. The master password is never stored; the vault
keeps only a random salt and an encrypted check value. If the master password is lost, the saved
passwords cannot be recovered.
