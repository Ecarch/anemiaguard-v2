-- Add country and UBIGEO fields to persons table
ALTER TABLE auth_schema.persons
    ADD COLUMN country_code CHAR(2),
    ADD COLUMN ubigeo       CHAR(6);

COMMENT ON COLUMN auth_schema.persons.country_code IS 'ISO 3166-1 alpha-2, e.g. PE, US';
COMMENT ON COLUMN auth_schema.persons.ubigeo       IS 'Peru UBIGEO (dept+prov+dist), only when country_code = ''PE''';
