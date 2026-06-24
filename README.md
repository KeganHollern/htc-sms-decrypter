# htc-sms-decrypter

Decrypt the SMS backups created by the **HTC Sense "Messages"** app (HTC 10, M8,
M9, A9, etc.) — the encrypted `SD_YYYYMMDD_xxxxxx_0` files it writes to
`/sdcard/sms_backup/` when you use its built‑in **"Back up SMS"** feature.

These backups are AES‑encrypted with a key the app derives itself, so you can't
just open them. This tool reproduces HTC's key derivation and decrypts the
backup **offline on your computer — no root required** — into a plain,
pipe‑delimited text table that you can read or convert to CSV.

> Works for the common **"old device" / "no password I set"** backups out of the
> box, and for **password‑protected** backups if you supply the password.

---

## What you get

A pipe‑delimited (`|`) text file: the first line is the column header, every
following line is one SMS. A helper script turns it into a tidy **CSV** with
`datetime, direction, number, body`.

---

## Requirements

- A **JDK** (`javac` + `java`), version 8 or newer. Modern JDKs already allow
  AES‑192, which this needs.
  - macOS: `brew install openjdk`
  - Debian/Ubuntu: `sudo apt install default-jdk`
- **adb** (Android Platform Tools) to pull the backup file off the phone.
- **Python 3** (optional) for the CSV/readable converter.

---

## Step‑by‑step

### 1. Make a backup on the phone (if you haven't already)
On the HTC phone: open **Messages → ⋮ menu → Back up / Restore SMS → Back up**.
This writes a file to internal storage at `/sdcard/sms_backup/SD_…_0`.

### 2. Copy the backup file to your computer
Enable **Settings → About → Software → tap Build number 7×** to unlock Developer
options, then **Developer options → USB debugging → On**, and connect by USB.

```bash
# list the backup file(s) on the phone
adb shell ls -l /sdcard/sms_backup/

# pull it to the current folder (use the real filename you saw above)
adb pull /sdcard/sms_backup/SD_20180101_123456_0 .
```

### 3. Build the tool

```bash
git clone <this-repo-url> htc-sms-decrypter
cd htc-sms-decrypter
javac -d build src/Cf.java src/HtcSmsDecrypt.java
```

### 4. Decrypt

```bash
java -cp build HtcSmsDecrypt SD_20180101_123456_0 messages.txt
```

You'll see something like:

```
format : no header (AES-192/ECB, 'old device' checkbox)
ok     : decrypted 1050544 bytes
output : /…/messages.txt
messages: 4915
columns: _id|thread_id|toa|address|person|date|…|body|…
```

### 5. (Optional) Convert to a spreadsheet / readable log

```bash
python3 tools/parse_sms.py messages.txt messages.csv --readable messages_readable.txt
```

- `messages.csv` → columns: `datetime, direction, number, body, epoch_ms`
- `messages_readable.txt` → `[date] << / >> number: body` (received `<<`, sent `>>`)

---

## Password‑protected backups

If, when creating the backup, you **typed a password** (instead of using the
"old device"/compatibility checkbox), pass that password as the third argument:

```bash
java -cp build HtcSmsDecrypt SD_20180101_123456_0 messages.txt "your-password"
```

The tool auto‑detects the format:

| Backup variant | On disk | Key |
| --- | --- | --- |
| "Old device" checkbox (default) | no header, AES‑192/**ECB**/PKCS5 | fixed password `htc20100416` |
| Password‑protected | `HTCMSGBACKUP_V1` + 16‑byte IV + AES‑192/**CBC**/PKCS5 | **your** password |

If you get `wrong password (padding check failed)`, the password is incorrect.

---

## Output columns

The header line lists HTC's raw columns; the most useful are:

| Column | Meaning |
| --- | --- |
| `address` | the other party's phone number / short code |
| `date` | timestamp, **epoch milliseconds** |
| `type` | `1` = received (inbox), `2` = sent |
| `body` | the message text |
| `read`, `thread_id`, `subject`, `service_center`, … | misc Android SMS fields |

In the raw text, fields are separated by `|`; literal pipes/quotes/newlines
inside a message are escaped as `\|`, `\'`, `\r`, `\n` (the CSV converter
un‑escapes them for you).

---

## How it works

The "Back up SMS" feature lives in HTC's Messages app
(`com.htc.sense.mms`, class `…ui.BackupActivity`). Decompiling it shows:

1. The SMS rows are written as a `|`‑delimited text table.
2. That text is encrypted with **AES‑192** (`PKCS5Padding`):
   - the "old device" checkbox path uses **ECB** and a **hardcoded password**
     `htc20100416`;
   - the password path uses **CBC** with an `HTCMSGBACKUP_V1` header + stored IV
     and your password.
3. The AES key is **not** PBKDF2 — it's HTC's `InsecureSHA1PRNGKeyDerivator`,
   i.e. seed an Apache‑Harmony **SHA1PRNG** with the UTF‑8 password bytes and
   squeeze out 24 bytes (AES‑192). That derivator is reimplemented in
   [`src/Cf.java`](src/Cf.java).

This tool just runs that derivation + AES in reverse.

---

## Safety & ethics

Use this **only on your own device and your own data**, or where you have
explicit authorization. It exists for personal data recovery / migration off
old HTC phones whose backups would otherwise be unreadable.

This repository contains **no message data** — only the decryption code. Keep it
that way: the included `.gitignore` excludes backup files and any decrypted
output so you don't accidentally commit private messages.

---

## License

[MIT](LICENSE).
