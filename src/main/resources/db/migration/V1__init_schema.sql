CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE devices(
    device_id VARCHAR(255) PRIMARY KEY,
    registered_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE sensors(
    id BIGSERIAL PRIMARY KEY,
    device_id VARCHAR(255) NOT NULL REFERENCES devices(device_id),
    sensor_type VARCHAR(255) NOT NULL,
    first_seen_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_sensors_device_id ON sensors(device_id);

CREATE TABLE plants(
    id BIGSERIAL PRIMARY KEY,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE telemetry_readings(
    id BIGSERIAL PRIMARY KEY,
    sensor_id BIGINT NOT NULL REFERENCES sensors(id),
    reading_value VARCHAR(255) NOT NULL,
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_telemetry_sensor_time ON telemetry_readings(sensor_id, recorded_at) INCLUDE (reading_value);

CREATE TABLE plant_sensor_assignments(
    id BIGSERIAL PRIMARY KEY,
    plant_id BIGINT NOT NULL REFERENCES plants(id),
    sensor_id BIGINT NOT NULL REFERENCES sensors(id),
    valid_from TIMESTAMPTZ NOT NULL DEFAULT now(),
    valid_to TIMESTAMPTZ,
    CHECK (valid_to IS NULL OR valid_to > valid_from),
    EXCLUDE USING gist (
        sensor_id WITH =,
        tstzrange(valid_from, valid_to, '[)') WITH &&
    )
);

CREATE INDEX idx_psa_plant_id ON plant_sensor_assignments(plant_id, valid_from) INCLUDE (sensor_id, valid_to);
CREATE INDEX idx_psa_sensor_current ON plant_sensor_assignments(sensor_id) WHERE valid_to IS NULL;
