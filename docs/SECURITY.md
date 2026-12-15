# Security Policy

## Supported Versions

We take security seriously. This section outlines which versions of Rhythm are currently supported with security updates.

| Version | Supported          |
| ------- | ------------------ |
| 5.7.x   | Yes                |
| 5.6.x   | Yes                |
| < 5.6   | No                 |

The current stable release is `5.7.521.1434` (December 9, 2026). Security fixes are shipped in the latest stable and nightly builds.

### Security-Relevant Design

- Backups written as `.rhythm` archives can be encrypted with a passphrase using PBKDF2-HMAC-SHA256 (210,000 iterations) and AES-256-GCM. Archives carry a SHA-256 payload digest in `manifest.json`.
- Streaming server credentials are stored with Android Keystore-backed encryption (`KeystoreSecretBox`).
- Rhythm declares no analytics, advertising, camera, microphone, location, contacts or photo-library permissions. See the [Permissions Guide](../wiki/Permissions.md) for the full manifest list.

## Reporting a Vulnerability

If you discover a security vulnerability in Rhythm, please help us by reporting it responsibly.

### How to Report

**Please do NOT report security vulnerabilities through public GitHub issues.**

Instead, please report security vulnerabilities by emailing:
- **Email**: [security@rhythmapp.dev](mailto:security@rhythmapp.dev)
- **Subject**: `[SECURITY] Vulnerability Report - Rhythm`

### What to Include

When reporting a security vulnerability, please include:

1. **Description**: A clear description of the vulnerability
2. **Steps to Reproduce**: Detailed steps to reproduce the issue
3. **Impact**: Potential impact and severity of the vulnerability
4. **Affected Versions**: Which versions are affected
5. **Environment**: Android version, device information
6. **Proof of Concept**: If possible, include a proof of concept

### Our Response Process

1. **Acknowledgment**: We will acknowledge receipt of your report within 48 hours
2. **Investigation**: We will investigate the report and determine its validity
3. **Updates**: We will provide regular updates on our progress (at least weekly)
4. **Fix**: If valid, we will work on a fix and coordinate disclosure
5. **Disclosure**: We will publicly disclose the vulnerability after a fix is available

### Responsible Disclosure

We kindly ask that you:

- Give us reasonable time to fix the issue before public disclosure
- Avoid accessing or modifying user data
- Do not perform DoS attacks or degrade the service
- Do not spam our systems with automated tools

### Recognition

We appreciate security researchers who help keep our users safe. With your permission, we may publicly acknowledge your contribution to our security.

### Contact

For security-related questions or concerns:
- **Email**: [security@rhythmapp.dev](mailto:security@rhythmapp.dev)
- **Telegram**: [Rhythm Support Group](https://t.me/RhythmSupport)

Thank you for helping keep Rhythm and its users secure!