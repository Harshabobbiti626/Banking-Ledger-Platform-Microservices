## Description
Briefly describe the change, rationale, and problem addressed.

## Architecture & Invariant Checklist
- [ ] Strict Double-Entry: Debits and credits balance with zero-sum invariant
- [ ] Concurrency Fencing: Redis distributed lock + row lock (`SELECT FOR UPDATE`) preserved
- [ ] Idempotency: `Idempotency-Key` validated and persisted before mutation
- [ ] Outbox/Inbox: No dual-write mutations introduced
- [ ] Cryptographic Chain: SHA-256 running hash chain verified
- [ ] Automated Tests: Added or updated unit and integration tests

## Related Issues
Closes #
