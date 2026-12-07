package pl.baran.seed;

import io.micronaut.context.annotation.Requires;
import io.micronaut.context.event.ApplicationEventListener;
import io.micronaut.runtime.server.event.ServerStartupEvent;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pl.baran.domain.entity.DeviceEntity;
import pl.baran.domain.entity.PlantEntity;
import pl.baran.domain.entity.PlantSensorAssignmentEntity;
import pl.baran.domain.entity.SensorEntity;
import pl.baran.domain.entity.TelemetryReadingEntity;
import pl.baran.domain.shared.SensorType;
import pl.baran.repository.DeviceRepository;
import pl.baran.repository.PlantRepository;
import pl.baran.repository.PlantSensorAssigmentRepository;
import pl.baran.repository.SensorRepository;
import pl.baran.repository.TelemetryReadingRepository;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Fills an empty database with dummy plants, devices, sensors and a week of telemetry.
 * Active only with the "seed" environment, e.g. {@code MICRONAUT_ENVIRONMENTS=seed mvn mn:run}.
 * Does nothing when the database already contains plants, so it is safe to run on every start.
 */
@Singleton
@Requires(env = "seed")
public class DataSeeder implements ApplicationEventListener<ServerStartupEvent> {

    private static final Logger LOG = LoggerFactory.getLogger(DataSeeder.class);

    private static final long RANDOM_SEED = 42L;
    private static final Duration HISTORY = Duration.ofDays(7);
    private static final Duration SENSOR_MOVED_AGO = Duration.ofDays(3);
    private static final Duration READING_INTERVAL = Duration.ofMinutes(15);

    private final PlantRepository plantRepository;
    private final DeviceRepository deviceRepository;
    private final SensorRepository sensorRepository;
    private final PlantSensorAssigmentRepository assignmentRepository;
    private final TelemetryReadingRepository readingRepository;

    public DataSeeder(PlantRepository plantRepository,
                      DeviceRepository deviceRepository,
                      SensorRepository sensorRepository,
                      PlantSensorAssigmentRepository assignmentRepository,
                      TelemetryReadingRepository readingRepository) {
        this.plantRepository = plantRepository;
        this.deviceRepository = deviceRepository;
        this.sensorRepository = sensorRepository;
        this.assignmentRepository = assignmentRepository;
        this.readingRepository = readingRepository;
    }

    @Override
    public void onApplicationEvent(ServerStartupEvent event) {
        seed();
    }

    @Transactional
    void seed() {
        if (plantRepository.count() > 0) {
            LOG.info("Database already contains data, skipping seeding");
            return;
        }

        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Instant historyStart = now.minus(HISTORY);
        Instant sensorMovedAt = now.minus(SENSOR_MOVED_AGO);

        PlantEntity monstera = plantRepository.save(new PlantEntity("Monstera"));
        PlantEntity basil = plantRepository.save(new PlantEntity("Basil"));
        PlantEntity cactus = plantRepository.save(new PlantEntity("Cactus"));
        plantRepository.save(new PlantEntity("Fern (no sensors)"));

        List<SensorEntity> livingRoomSensors = createDeviceWithSensors("device-living-room");
        List<SensorEntity> kitchenSensors = createDeviceWithSensors("device-kitchen");
        List<SensorEntity> windowsillSensors = createDeviceWithSensors("device-windowsill");

        assign(monstera, livingRoomSensors, historyStart, null);
        assign(basil, kitchenSensors, historyStart, null);
        // The windowsill device was first on the cactus and then moved to the basil.
        assign(cactus, windowsillSensors, historyStart, sensorMovedAt);
        assign(basil, windowsillSensors, sensorMovedAt, null);

        List<SensorEntity> allSensors = new ArrayList<>();
        allSensors.addAll(livingRoomSensors);
        allSensors.addAll(kitchenSensors);
        allSensors.addAll(windowsillSensors);

        Random random = new Random(RANDOM_SEED);
        List<TelemetryReadingEntity> readings = new ArrayList<>();
        for (SensorEntity sensor : allSensors) {
            readings.addAll(generateReadings(sensor, readingTimes(historyStart, now), random));
        }
        readingRepository.saveAll(readings);

        LOG.info("Seeded 4 plants, 3 devices, {} sensors and {} readings", allSensors.size(), readings.size());
    }

    private List<SensorEntity> createDeviceWithSensors(String deviceKey) {
        DeviceEntity device = deviceRepository.save(new DeviceEntity(deviceKey));
        List<SensorEntity> sensors = new ArrayList<>();
        for (SensorType type : SensorType.values()) {
            String sensorKey = type.name().toLowerCase(Locale.ROOT);
            sensors.add(sensorRepository.save(new SensorEntity(device, sensorKey, type)));
        }
        return sensors;
    }

    private void assign(PlantEntity plant, List<SensorEntity> sensors, Instant validFrom, Instant validTo) {
        for (SensorEntity sensor : sensors) {
            assignmentRepository.save(new PlantSensorAssignmentEntity(plant, sensor, validFrom, validTo));
        }
    }

    private List<Instant> readingTimes(Instant from, Instant to) {
        List<Instant> times = new ArrayList<>();
        for (Instant time = from; !time.isAfter(to); time = time.plus(READING_INTERVAL)) {
            times.add(time);
        }
        return times;
    }

    private List<TelemetryReadingEntity> generateReadings(SensorEntity sensor, List<Instant> times, Random random) {
        ReadingSimulator simulator = ReadingSimulator.forType(sensor.getSensorType(), random);
        List<TelemetryReadingEntity> readings = new ArrayList<>();
        for (Instant time : times) {
            readings.add(new TelemetryReadingEntity(sensor, simulator.nextValueAt(time), time));
        }
        return readings;
    }

    /** Produces plausible, slowly changing values for one sensor. */
    private interface ReadingSimulator {

        double nextValueAt(Instant time);

        static ReadingSimulator forType(SensorType type, Random random) {
            return switch (type) {
                case TEMPERATURE -> new TemperatureSimulator(random);
                case HUMIDITY -> new HumiditySimulator(random);
                case SOIL_MOISTURE -> new SoilMoistureSimulator(random);
            };
        }

        /** Rounds to one decimal place, like a real sensor would report. */
        static double round(double value) {
            return Math.round(value * 10) / 10.0;
        }

        /** Daily cycle between -1 and 1 with the peak at 15:00 UTC and the minimum at 03:00 UTC. */
        static double dailyCycle(Instant time) {
            int hoursPerDay = 24;
            int hoursBeforeCycleStarts = 9;
            ZonedDateTime utcTime = time.atZone(ZoneOffset.UTC);
            double hourOfDay = utcTime.getHour() + utcTime.getMinute() / 60.0;
            return Math.sin((hourOfDay - hoursBeforeCycleStarts) / hoursPerDay * 2 * Math.PI);
        }
    }

    private static final class TemperatureSimulator implements ReadingSimulator {

        private static final double AVERAGE_CELSIUS = 21;
        private static final double DAILY_SWING_CELSIUS = 3;
        private static final double NOISE_CELSIUS = 0.3;

        private final Random random;

        private TemperatureSimulator(Random random) {
            this.random = random;
        }

        @Override
        public double nextValueAt(Instant time) {
            double value = AVERAGE_CELSIUS + DAILY_SWING_CELSIUS * ReadingSimulator.dailyCycle(time) + random.nextGaussian() * NOISE_CELSIUS;
            return ReadingSimulator.round(value);
        }
    }

    private static final class HumiditySimulator implements ReadingSimulator {

        private static final double AVERAGE_PERCENT = 55;
        private static final double DAILY_SWING_PERCENT = 10;
        private static final double NOISE_PERCENT = 1;

        private final Random random;

        private HumiditySimulator(Random random) {
            this.random = random;
        }

        @Override
        public double nextValueAt(Instant time) {
            // Air is driest when it is warmest.
            double value = AVERAGE_PERCENT - DAILY_SWING_PERCENT * ReadingSimulator.dailyCycle(time) + random.nextGaussian() * NOISE_PERCENT;
            return ReadingSimulator.round(value);
        }
    }

    /** Soil slowly dries out and is "watered" back up once it gets too dry. */
    private static final class SoilMoistureSimulator implements ReadingSimulator {

        private static final double INITIAL_PERCENT = 70;
        private static final double MIN_PERCENT_BEFORE_WATERING = 25;
        private static final double WATERED_MIN_PERCENT = 75;
        private static final double WATERED_RANDOM_RANGE_PERCENT = 5;
        private static final double MIN_DRYING_PER_READING = 0.05;
        private static final double DRYING_RANDOM_RANGE = 0.05;

        private final Random random;
        private double currentPercent = INITIAL_PERCENT;

        private SoilMoistureSimulator(Random random) {
            this.random = random;
        }

        @Override
        public double nextValueAt(Instant time) {
            currentPercent -= MIN_DRYING_PER_READING + random.nextDouble() * DRYING_RANDOM_RANGE;
            if (currentPercent < MIN_PERCENT_BEFORE_WATERING) {
                currentPercent = WATERED_MIN_PERCENT + random.nextDouble() * WATERED_RANDOM_RANGE_PERCENT;
            }
            return ReadingSimulator.round(currentPercent);
        }
    }
}
