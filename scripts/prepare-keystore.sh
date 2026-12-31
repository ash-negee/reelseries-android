#!/usr/bin/env bash
set -euo pipefail

# Generates a production Android release keystore outside this repo
# and optionally uploads the 4 signing secrets directly to GitHub Actions.
# Never commit the generated .jks file or print its passwords.

REPO="${GITHUB_REPO:-ash-negee/reelseries-android}"
KEY_DIR="${KEY_DIR:-$HOME/.android-keys}"
KEYSTORE_PATH="$KEY_DIR/reelseries-release.jks"
KEY_ALIAS="${KEY_ALIAS:-reelseries}"

if ! command -v keytool >/dev/null 2>&1; then
  echo "Error: keytool not found. Install JDK 17+ or Android Studio first." >&2
  exit 1
fi

mkdir -p "$KEY_DIR"
chmod 700 "$KEY_DIR"

if [ -e "$KEYSTORE_PATH" ]; then
  echo "Error: Keystore already exists at $KEYSTORE_PATH" >&2
  echo "Refusing to overwrite an existing signing key." >&2
  exit 1
fi

read -rsp "Enter keystore password (min 6 chars): " STORE_PASS
echo
if [ "${#STORE_PASS}" -lt 6 ]; then
  echo "Error: Password must be at least 6 characters." >&2
  exit 1
fi
read -rsp "Confirm keystore password: " STORE_PASS_CONFIRM
echo
if [ "$STORE_PASS" != "$STORE_PASS_CONFIRM" ]; then
  echo "Error: Passwords do not match." >&2
  exit 1
fi

read -rsp "Enter key password (press Enter to reuse keystore password): " KEY_PASS
echo
if [ -z "$KEY_PASS" ]; then
  KEY_PASS="$STORE_PASS"
fi

read -rp "Certificate Common Name (CN) [ReelSeries]: " CERT_CN
CERT_CN="${CERT_CN:-ReelSeries}"
read -rp "Country code (2 letters) [IN]: " CERT_C
CERT_C="${CERT_C:-IN}"

export STORE_PASS KEY_PASS
keytool -genkeypair -v \
  -storetype PKCS12 \
  -keystore "$KEYSTORE_PATH" \
  -alias "$KEY_ALIAS" \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000 \
  -storepass:env STORE_PASS \
  -keypass:env KEY_PASS \
  -dname "CN=$CERT_CN, C=$CERT_C"

chmod 600 "$KEYSTORE_PATH"

echo
echo "Keystore created at: $KEYSTORE_PATH"
echo "Key alias:           $KEY_ALIAS"
echo
echo "Certificate fingerprint (save this alongside your backup):"
keytool -list -v -keystore "$KEYSTORE_PATH" -alias "$KEY_ALIAS" -storepass:env STORE_PASS | grep -E "Owner:|Valid from:|SHA256:"

echo
if command -v gh >/dev/null 2>&1; then
  read -rp "Upload all 4 secrets to GitHub repo '$REPO' now? [y/N]: " UPLOAD_GH
  if [[ "$UPLOAD_GH" =~ ^[Yy]$ ]]; then
    base64 < "$KEYSTORE_PATH" | tr -d '\r\n' | gh secret set RELEASE_KEYSTORE_BASE64 --repo "$REPO"
    printf '%s' "$STORE_PASS" | gh secret set KEYSTORE_PASSWORD --repo "$REPO"
    printf '%s' "$KEY_ALIAS" | gh secret set KEY_ALIAS --repo "$REPO"
    printf '%s' "$KEY_PASS" | gh secret set KEY_PASSWORD --repo "$REPO"
    echo "Uploaded secrets to $REPO."
  fi
else
  echo "Install GitHub CLI (gh) or add these 4 secrets manually in GitHub -> Settings -> Secrets and variables -> Actions:"
  echo "  RELEASE_KEYSTORE_BASE64"
  echo "  KEYSTORE_PASSWORD"
  echo "  KEY_ALIAS ($KEY_ALIAS)"
  echo "  KEY_PASSWORD"
fi

echo
echo "IMPORTANT: Back up $KEYSTORE_PATH AND your password to a password manager / encrypted cloud backup."
echo "If you lose them, you cannot ship in-place updates to existing installs."
