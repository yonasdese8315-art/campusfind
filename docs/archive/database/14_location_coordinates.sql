USE campusfind;
GO
SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
SET XACT_ABORT ON;
GO

/*
  Adds optional, source-tracked campus coordinates. Existing location rows are
  preserved as active dropdown entries; none are assigned coordinates by this
  migration. New unverified locations are stored as inactive drafts by the API.
  Review and rehearse on a backup before applying to a shared or production DB.
*/

IF OBJECT_ID('dbo.LOCATIONS', 'U') IS NULL
    THROW 51000, 'LOCATIONS must exist before applying migration 14.', 1;
GO

IF COL_LENGTH('dbo.LOCATIONS', 'latitude') IS NULL
    ALTER TABLE dbo.LOCATIONS ADD latitude DECIMAL(9,6) NULL;
IF COL_LENGTH('dbo.LOCATIONS', 'longitude') IS NULL
    ALTER TABLE dbo.LOCATIONS ADD longitude DECIMAL(9,6) NULL;
IF COL_LENGTH('dbo.LOCATIONS', 'coordinates_verified') IS NULL
    ALTER TABLE dbo.LOCATIONS ADD coordinates_verified BIT NULL;
IF COL_LENGTH('dbo.LOCATIONS', 'coordinate_source') IS NULL
    ALTER TABLE dbo.LOCATIONS ADD coordinate_source NVARCHAR(250) NULL;
IF COL_LENGTH('dbo.LOCATIONS', 'coordinates_verified_at') IS NULL
    ALTER TABLE dbo.LOCATIONS ADD coordinates_verified_at DATETIME2(0) NULL;
IF COL_LENGTH('dbo.LOCATIONS', 'coordinates_verified_by_user_id') IS NULL
    ALTER TABLE dbo.LOCATIONS ADD coordinates_verified_by_user_id INT NULL;
IF COL_LENGTH('dbo.LOCATIONS', 'is_draft') IS NULL
    ALTER TABLE dbo.LOCATIONS ADD is_draft BIT NULL;
GO

/* Existing locations remain available through the text dropdown and are not
   treated as new drafts. Coordinates remain NULL until verified by staff. */
UPDATE dbo.LOCATIONS SET coordinates_verified = 0 WHERE coordinates_verified IS NULL;
UPDATE dbo.LOCATIONS SET is_draft = 0 WHERE is_draft IS NULL;
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.default_constraints dc
    JOIN sys.columns c ON c.object_id = dc.parent_object_id AND c.column_id = dc.parent_column_id
    WHERE dc.parent_object_id = OBJECT_ID('dbo.LOCATIONS') AND c.name = 'coordinates_verified'
)
    ALTER TABLE dbo.LOCATIONS ADD CONSTRAINT DF_LOCATIONS_coordinates_verified DEFAULT (0) FOR coordinates_verified;
IF NOT EXISTS (
    SELECT 1 FROM sys.default_constraints dc
    JOIN sys.columns c ON c.object_id = dc.parent_object_id AND c.column_id = dc.parent_column_id
    WHERE dc.parent_object_id = OBJECT_ID('dbo.LOCATIONS') AND c.name = 'is_draft'
)
    ALTER TABLE dbo.LOCATIONS ADD CONSTRAINT DF_LOCATIONS_is_draft DEFAULT (0) FOR is_draft;
GO

IF COLUMNPROPERTY(OBJECT_ID('dbo.LOCATIONS'), 'coordinates_verified', 'AllowsNull') = 1
    ALTER TABLE dbo.LOCATIONS ALTER COLUMN coordinates_verified BIT NOT NULL;
IF COLUMNPROPERTY(OBJECT_ID('dbo.LOCATIONS'), 'is_draft', 'AllowsNull') = 1
    ALTER TABLE dbo.LOCATIONS ALTER COLUMN is_draft BIT NOT NULL;
GO

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_LOCATIONS_COORDINATES_VERIFIED_BY_USERS')
    ALTER TABLE dbo.LOCATIONS ADD CONSTRAINT FK_LOCATIONS_COORDINATES_VERIFIED_BY_USERS
        FOREIGN KEY (coordinates_verified_by_user_id) REFERENCES dbo.USERS(user_id);
GO

IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = 'CK_LOCATIONS_coordinates_pair')
    ALTER TABLE dbo.LOCATIONS ADD CONSTRAINT CK_LOCATIONS_coordinates_pair
        CHECK ((latitude IS NULL AND longitude IS NULL) OR (latitude IS NOT NULL AND longitude IS NOT NULL));
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = 'CK_LOCATIONS_latitude_range')
    ALTER TABLE dbo.LOCATIONS ADD CONSTRAINT CK_LOCATIONS_latitude_range
        CHECK (latitude IS NULL OR latitude BETWEEN -90 AND 90);
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = 'CK_LOCATIONS_longitude_range')
    ALTER TABLE dbo.LOCATIONS ADD CONSTRAINT CK_LOCATIONS_longitude_range
        CHECK (longitude IS NULL OR longitude BETWEEN -180 AND 180);
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = 'CK_LOCATIONS_verified_metadata')
    ALTER TABLE dbo.LOCATIONS ADD CONSTRAINT CK_LOCATIONS_verified_metadata
        CHECK (coordinates_verified = 0 OR (
            latitude IS NOT NULL AND longitude IS NOT NULL
            AND coordinate_source IS NOT NULL AND LEN(LTRIM(RTRIM(coordinate_source))) > 0
            AND coordinates_verified_at IS NOT NULL
            AND coordinates_verified_by_user_id IS NOT NULL
            AND is_draft = 0
        ));
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = 'CK_LOCATIONS_draft_not_active')
    ALTER TABLE dbo.LOCATIONS ADD CONSTRAINT CK_LOCATIONS_draft_not_active
        CHECK (is_draft = 0 OR is_active = 0);
GO

PRINT 'Migration 14 added optional verified location coordinates without assigning coordinates to existing rows.';
GO
