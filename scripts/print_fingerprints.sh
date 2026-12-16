#!/usr/bin/env bash
set -euo pipefail

KEYSTORE="${1:-$HOME/venom-command-release.jks}"
ALIAS="${2:-venom_command_release}"

if [ ! -f "$KEYSTORE" ]; then
  echo "Creating new release keystore at $KEYSTORE ..."
  keytool -genkeypair -v \
    -keystore "$KEYSTORE" \
    -storetype PKCS12 \
    -keyalg RSA \
    -keysize 2048 \
    -validity 10000 \
    -alias "$ALIAS"
fi

echo "=== SHA-1 & SHA-256 Fingerprints for com.venomai.admin ==="
keytool -list -v -keystore "$KEYSTORE" -alias "$ALIAS" | grep -E "SHA1:|SHA256:"
