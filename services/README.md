# services/

Minimal slices of the production services, enough for the ops agent to locate and
fix root causes. Synthetic, not buildable.

| Service | Files | Owner (on-call) |
|---|---|---|
| payment-service | `payment-service/src/main/java/com/bts/payments/PaymentService.java` | payments-oncall |
| signing-service | `signing-service/config/prod.yaml` | media-oncall |
| auth-service | `auth-service/config/prod.yaml` | identity-oncall |
| tenant-config-service | `tenant-config-service/feature-flags/cohort-b.yaml` | platform-oncall |
