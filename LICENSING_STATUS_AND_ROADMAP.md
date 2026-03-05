# Algomeet Licensing Module — Current State & Roadmap

**Document Purpose:**
This file captures the **current implementation status**, **design intent**, and **forward roadmap** of the Algomeet Offline Licensing System.
It is meant to live with the codebase for operational clarity and future contributors.

---

## ✅ Current Implementation State (V1 — Production Baseline)

Algomeet now supports **fully offline, cryptographically signed licensing** suitable for deployment in restricted environments such as:

* Police Networks
* Hospitals
* Government Institutions
* Air-gapped Enterprise Infrastructure

No outbound connectivity is required for license validation.

---

## 🔐 Implemented Capabilities

### ✔ Offline License Verification

* RSA-signed `.lic` file issued by Licensing Service
* Verified locally using `licensing-offline-verifier` library
* Public keys loaded from configurable filesystem paths
* Supports **key rotation** via `keyId`

### ✔ Startup License Validation

* License is verified at application startup
* System **fails fast** if:

    * Signature invalid
    * Product mismatch
    * License expired

### ✔ Seat Enforcement (User Limit Control)

Seat availability enforced during:

* Individual user creation
* Bulk user import

Seat limit derived from license feature:

```
USER_LIMIT_<N>
Example: USER_LIMIT_500
```

### ✔ Department + Role Integration

* Licensing tied into onboarding workflows
* No bypass path exists for provisioning users

### ✔ Admin Operational APIs

| Endpoint                         | Purpose                                |
| -------------------------------- | -------------------------------------- |
| `GET /api/admin/license/usage`   | View seat usage vs licensed capacity   |
| `POST /api/admin/license/reload` | Reload updated license without restart |

### ✔ Configurable Deployment (No Hardcoding)

Configured via `application.yml`:

```yaml
algomeet:
  license:
    product-code: ALGOMEET
    license-file-path: /etc/algomeet/license/license.lic
    public-keys:
      algoframe-key-2025-01: /etc/algomeet/keys/key1.pub.der
      algoframe-key-2026-01: /etc/algomeet/keys/key2.pub.der
```

### ✔ Air-Gapped Ready

System does **not call** licensing-service at runtime.

License lifecycle is:

```
Issue License → Deliver File → Install → Verify Locally
```

---

## 🧠 Architectural Model

```
Licensing-Service (Online)
        ↓ issues signed license
------------------------------------------------
Customer Environment (Offline)

Algomeet User-Service
  → Loads license
  → Verifies signature
  → Enforces seat limits
  → Provides admin visibility
```

This separation ensures:

* Security
* Legal enforceability
* Deployability in restricted networks

---

## 📊 What “Done” Means for V1

The system now satisfies:

* Offline cryptographic validation ✔
* User-seat enforcement ✔
* Runtime observability ✔
* Zero-downtime renewal ✔
* Configurable key rotation ✔
* No external dependency ✔

This is considered **Production-Ready Licensing (V1)**.

---

## 🔜 Phase 2 — Operational Hardening (Planned Next)

These improvements address real-world operational behavior.

### 1️⃣ Grace Period After Expiry *(Recommended)*

Allow configurable buffer window before enforcement lockout.

Example:

```yaml
algomeet:
  license:
    grace-days: 7
```

Prevents accidental outages during renewal cycles.

---

### 2️⃣ Seat Usage Warning Threshold

Trigger warnings when nearing limit (e.g., 90% consumption).

Purpose:

* Avoid sudden onboarding failures.

---

### 3️⃣ License Health Indicator

Expose actuator visibility:

```
/actuator/health/licensing
```

States:

* UP
* WARNING
* EXPIRED

---

## 🔭 Phase 3 — Enterprise Observability (Future)

These are valuable when scaling deployments.

### Metrics Export (Prometheus)

Expose:

```
algomeet_license_seats_used
algomeet_license_seats_limit
algomeet_license_expiry_timestamp
```

---

### Automatic License Reload (File Watcher)

Detect license replacement automatically instead of manual reload.

---

### Advanced Key Rotation Policy

Support staged trust windows for compliance environments.

---

## 🚫 Explicitly Out of Scope (By Design)

The following are intentionally NOT implemented:

* Online license validation calls
* Floating/concurrent seat tracking
* Telemetry reporting to Algoframe
* Cloud enforcement dependency

This keeps deployments sovereign and secure.

---

## 📦 Related Components

| Component                    | Responsibility                |
| ---------------------------- | ----------------------------- |
| `licensing-service`          | Issues signed licenses        |
| `licensing-offline-verifier` | Performs signature validation |
| `user-service`               | Enforces license at runtime   |

---

## 🏁 Operational Lifecycle

```
Customer purchases license
        ↓
License issued by Algoframe
        ↓
Customer installs .lic file
        ↓
Algomeet validates locally
        ↓
Seats enforced automatically
        ↓
Renewal handled via license replacement + reload
```

---

## 📌 Ownership

Licensing enforcement is **owned by user-service**,
not by auth-service or gateway, ensuring provisioning cannot bypass checks.

---

**Last Updated:** (Commit Time)
**Maintained By:** Algomeet Backend Team
