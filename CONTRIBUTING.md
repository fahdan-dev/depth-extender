# Contributing

Start with the [compatibility matrix](docs/compatibility.md) and [request flow](docs/implementation.md). Use the issue form that fits the problem. Check for an existing report before filing a new one.

## Evidence for a new profile

Record the codename, full firmware release, SDK, editor version and active APK digest, Vector build and module version. Test a working built-in preset and an uncached custom still separately. Report the worker wait and visual result separately. A delayed foreground is useful evidence. A generic error alone cannot identify a timeout.

Keep reports public-safe. Omit images, device and account identifiers, connection details, private paths, full logs and private binaries. Submit only a few redacted relevant messages. Follow the [security policy](SECURITY.md) for sensitive issues.

## Changes

1. Branch from `main` and keep the change focused. Explain which observed behavior it addresses.
2. Preserve the owner, process, editor and request checks. Do not bypass authorization or hook global Java methods. Each new editor profile needs independent method, field, digest and preview evidence.
3. Add success and failure tests. Run the [build checks and timing harness](docs/build.md). State which checks ran on a desktop and which ran on a device.
4. Include recovery implications, limitations and documentation updates. Leave private editor, framework, model, signing and device files outside the checkout.

Submit a pull request with the checklist completed. Contributions are accepted under the [Apache License 2.0](LICENSE). Keep applicable third-party notices intact.
