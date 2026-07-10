-- Hibernate 6 + @Enumerated(EnumType.STRING) with length=1 expects CHAR, not VARCHAR.
-- V008 incorrectly changed sex to VARCHAR. Revert to CHAR(1).
ALTER TABLE clinical.children
    ALTER COLUMN sex TYPE CHAR(1);
