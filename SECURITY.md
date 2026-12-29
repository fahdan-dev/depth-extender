# Security policy

The current experimental prerelease is the only version under review. There is no guaranteed response time. This project runs code inside a privileged editor process. Treat unexpected execution outside the intended scope, incorrect identity checks and suspected artifact tampering as sensitive.

## Report privately

Use **Security → Report a vulnerability** on GitHub when available. If private reporting is unavailable, open a public issue requesting a private contact channel from **zuki**. Leave out the vulnerability details until a private channel is established.

Include the affected release, a minimal reproduction, observed impact and any safe mitigation. Remove photos, device identifiers, connection details, credentials, personal paths and unrelated logs. Never attach proprietary software or private keys.

## Reduce exposure

Verify the tested APK and editor fingerprints before activation. Restrict Vector scope to the owner editor. If behavior is unexpected, exit the editor and [disable the module](docs/installation.md#rollback). For a suspected release integrity problem, keep the suspect file offline and report its digest. CI never signs or publishes official APKs.
