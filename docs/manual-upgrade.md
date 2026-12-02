# Manual upgrade to the Paper 26.2 schema

Automatic migration from historical ProtectionStones installations is not supported.
Before upgrading, stop the server and back up the entire server, including
ProtectionStones data, WorldGuard data, worlds, and player inventories.

Use the previous supported release to complete any historical UUID and region
upgrades. On a separate test server, generate a fresh configuration with this
release and manually transfer compatible settings and messages from the backup.
The fresh `config.toml` contains `protectionstones_schema = "paper-26.2-1"`;
an existing non-empty data directory with a missing, unknown, or unreadable
marker is rejected rather than upgraded.

Convert ProtectionStones message templates, item names and lore, and event
messages to MiniMessage manually (for example, `<red>Warning</red>` instead of
`&cWarning`). Ampersands are literal in these fields. Review placeholders and
test the resulting messages; do not apply this conversion to WorldGuard flag
values, which remain in WorldGuard's format.

Review block settings against the supplied `block1.toml`; legacy item tags may
require affected items to be reissued. Verify regions, flags, owners, and
protection behavior with WorldGuard on the test server before deploying.
WorldGuard owns its region and flag formats; this release does not convert them.

Do not add or change `protectionstones_schema` merely to bypass the startup
check. The marker identifies data prepared for this release, not proof that
legacy data has been migrated. Keep the backup until the upgraded server has
been verified, and restore the previous release and backup if verification fails.
