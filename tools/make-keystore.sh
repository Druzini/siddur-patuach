#!/bin/sh
# Creates the release signing key. Run it yourself, once; you choose the password.
# Keep a copy of the key file and the password outside this computer: an update must be signed with the same key.
set -eu
cd "$(dirname "$0")/.."
KEY="$HOME/siddur-patuach-release.jks"
KEYTOOL="${JAVA_HOME:-/usr/local/opt/openjdk@21}/bin/keytool"
[ -x "$KEYTOOL" ] || KEYTOOL=keytool
for f in "$KEY" keystore.properties; do
    if [ -e "$f" ]; then echo "$f already exists; nothing was changed."; exit 1; fi
done
trap 'stty echo 2>/dev/null || true' EXIT INT TERM
stty -echo
printf 'Choose a password (at least 8 letters and digits): '; read -r PASS; echo
printf 'Again: '; read -r AGAIN; echo
stty echo
[ "$PASS" = "$AGAIN" ] || { echo "The passwords differ."; exit 1; }
case "$PASS" in *[!A-Za-z0-9]*) echo "Use only English letters and digits."; exit 1;; esac
[ "${#PASS}" -ge 8 ] || { echo "Too short."; exit 1; }
umask 077
export PASS
"$KEYTOOL" -genkeypair -keystore "$KEY" -storetype PKCS12 -alias siddur -keyalg RSA -keysize 4096 -validity 10000 \
    -dname "CN=Siddur Patuach" -storepass:env PASS -keypass:env PASS
printf 'storeFile=%s\nkeyAlias=siddur\npassword=%s\n' "$KEY" "$PASS" > keystore.properties
echo "Done. Key: $KEY"
echo "Back up that file and the password now."
