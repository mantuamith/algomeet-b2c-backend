# LICENSE INSTALLATION GUIDE

## Algomeet — Offline License Installation Guide

This document explains how to install, configure, and validate the **offline license** for Algomeet in a customer-controlled environment.

This process is designed for **air-gapped / secure deployments** where no internet connectivity is allowed.

---

## 📦 What You Receive From Algoframe

You will receive:

| File          | Description                                        |
| ------------- | -------------------------------------------------- |
| `license.lic` | Signed offline license file                        |
| `*.pub.der`   | Public key(s) used to verify the license signature |

Example:

```text
license.lic
algoframe-key-2025-01.pub.der
```

---

## 📁 Step 1 — Create Required Directories

Create the expected directory structure on the server running **user-service**:

```bash
sudo mkdir -p /etc/algomeet/license
sudo mkdir -p /etc/algomeet/keys
```

Set secure permissions:

```bash
sudo chown -R algomeet:algomeet /etc/algomeet
sudo chmod -R 750 /etc/algomeet
```

---

## 📥 Step 2 — Install License File

Copy the license file:

```bash
sudo cp license.lic /etc/algomeet/license/license.lic
```

---

## 🔑 Step 3 — Install Public Key(s)

Copy the provided public key(s):

```bash
sudo cp algoframe-key-2025-01.pub.der /etc/algomeet/keys/
```

Multiple keys may be installed for **key rotation support**.

---

## ⚙️ Step 4 — Configure Algomeet

Update `application.yml` in **user-service**:

```yaml
algomeet:
  license:
    product-code: ALGOMEET
    license-file-path: /etc/algomeet/license/license.lic

    public-keys:
      algoframe-key-2025-01: /etc/algomeet/keys/algoframe-key-2025-01.pub.der
```

> The `keyId` **must match** what Algoframe issued.

---

## 🚀 Step 5 — Start / Restart User Service

```bash
systemctl restart algomeet-user-service
```

or (local run):

```bash
mvn spring-boot:run
```

---

## ✅ Step 6 — Verify License Loaded Successfully

Check logs:

```bash
grep "License verified" application.log
```

Expected behavior:

* Service starts normally
* No license errors thrown
* Seat enforcement becomes active

---

## 🔍 Step 7 — Validate Via Admin API

Check license usage:

```http
GET /api/admin/license/usage
```

Example Response:

```json
{
  "product": "ALGOMEET",
  "plan": "ENTERPRISE",
  "licensedSeats": 500,
  "usedSeats": 132,
  "availableSeats": 368,
  "expiresAt": "2026-12-31T23:59:59Z"
}
```

---

## 🔄 Step 8 — Updating / Renewing License (No Restart Needed)

Replace the file:

```bash
cp new-license.lic /etc/algomeet/license/license.lic
```

Reload dynamically:

```http
POST /api/admin/license/reload
```

No downtime required.

---

## 🛑 Enforcement Behavior

| Condition          | Result                    |
| ------------------ | ------------------------- |
| License expired    | Service refuses new users |
| Seat limit reached | User creation blocked     |
| Invalid signature  | Service startup fails     |
| Product mismatch   | License rejected          |

Existing users remain unaffected.

---

## 🔐 Security Model

Algomeet validates licenses using:

* RSA-SHA256 signature verification
* Immutable canonical payload validation
* Key-based trust (no shared secrets)
* No external license calls

This guarantees:

✔ Tamper-proof licensing
✔ Offline operation
✔ Customer data sovereignty
✔ No runtime dependency on Algoframe

---

## 🧰 Troubleshooting

### ❌ Error: `License signature invalid`

Check:

* Correct public key installed
* Key matches license `keyId`

---

### ❌ Error: `License product mismatch`

Ensure configuration matches issued product:

```yaml
product-code: ALGOMEET
```

---

### ❌ Error: `License expired`

Install renewed license and call:

```http
POST /api/admin/license/reload
```

---

### ❌ Error: `Seat limit exceeded`

This is expected enforcement behavior.
Upgrade license to increase capacity.

---

## 📜 License Lifecycle

```text
Algoframe Issues License
        ↓
Customer Installs Files
        ↓
Algomeet Verifies Offline
        ↓
Seats Enforced Automatically
        ↓
Renewal = Replace File + Reload
```

---

## 📞 Support Information

When contacting Algoframe support, provide:

* Organization Code
* Product Code
* License ID (from usage endpoint)
* Current expiration date

---

**Document Version:** 1.0
**Applies To:** Algomeet Enterprise (Offline Licensed Deployments)
