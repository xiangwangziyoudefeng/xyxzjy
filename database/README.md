# Database

The development container executes scripts in `init/` in filename order when its data volume is first created.

The user schema was added in stage 2 as `02-create-user-table.sql`. Stage 3 adds normalized categories, goods, ordered goods images, indexes and foreign keys in `03-create-goods-tables.sql`. Stage 4 adds transaction-safe order snapshots and lifecycle indexes in `04-create-orders-table.sql`. Instant chat adds the indexed, relational message store in `05-create-message-table.sql`. Administration adds the report workflow and changes new goods to pending moderation in `06-create-report-table.sql`. Production integrity checks are added by `07-production-hardening.sql`. Development-only encoding and demo seeds are `08` and `09`. Durable favorites and completed-order reviews are added by `10-create-favorite-and-review-tables.sql`.

Existing MySQL volumes do not automatically rerun new initialization scripts. Back up the database and apply only new numbered scripts once, in order. The scripts are the authoritative schema for fresh deployments; never run the whole directory again against an existing production database.
