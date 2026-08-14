# Backup, Recovery, And Rollback

## Backup

Run `scripts/backup-db.ps1` with `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, and
`DB_PASSWORD` exported. It uses a transaction-consistent `mysqldump` and does not put
the password on the command line. Encrypt backups, store them outside the application
host, retain daily/weekly copies according to policy, and monitor completion.

## Restore Test

Create an empty, isolated database and run:

```powershell
.\scripts\restore-db.ps1 -BackupFile .\backups\studentos_ai-TIMESTAMP.sql `
  -TargetDatabase studentos_ai_restore_test -ConfirmRestore
```

Validate table counts, foreign keys, login, one read path per module, and application
health before declaring the backup usable. Never test restoration over the active database.

## Recovery

For application failure, inspect health/logs and restart or redeploy the previous image.
For database failure, isolate writes, restore the newest verified backup to replacement
infrastructure, run integrity checks, then switch the application connection. For bad
configuration, restore the last secret-manager/environment version. For frontend failure,
roll back the same application image because static assets ship with Spring Boot.

## Rollback

Application rollback means redeploying the previous immutable image. Database migrations
are forward-only by default; take a backup before migration and write an explicit reviewed
compensating migration. Never drop tables or restore over current data as an ordinary rollback.
