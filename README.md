# Password Vault

A desktop password manager written in Java with a JavaFX interface. It keeps your logins
(site, username and password) in an encrypted database on your computer, so they are still
there every time the app starts. It also rates how strong each password is, warns about
passwords that are on a list of commonly used passwords, and generates strong random passwords.

## Planned features

- One master password unlocks the vault. Passwords are encrypted with AES-256-GCM, using a key
  made from the master password with PBKDF2. The master password itself is never stored.
- Logins are saved in a local SQLite database and loaded again on every startup.
- Every password is rated weak, fair or strong.
- Passwords on a list of commonly used passwords are always rated weak.
- A generator makes strong random passwords.

## Design

The starting class design is in `password-vault.puml` (PlantUML). It covers the program logic
only, with no JavaFX classes.
