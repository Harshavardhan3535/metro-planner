package com.metro.metro_planner.bootstrap;

import com.metro.metro_planner.domain.*;
import com.metro.metro_planner.domain.LineStation.Confidence;
import com.metro.metro_planner.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Component
public class DataImporter implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataImporter.class);
    private static final String CSV_PATH = "v1_data.csv";
    private static final String CITY_NAME = "Visakhapatnam";
    private static final String VERSION_LABEL = "v1";
    private static final String SOURCE_URL = "https://amrc.ap.gov.in/vizag-metro.php";
    private static final LocalDate CAPTURED_ON = LocalDate.of(2026, 12, 10);

    private final CityRepository cityRepo;
    private final PlanVersionRepository versionRepo;
    private final StationRepository stationRepo;
    private final StationAliasRepository aliasRepo;
    private final LineRepository lineRepo;
    private final LineStationRepository lineStationRepo;

    public DataImporter(CityRepository cityRepo,
                        PlanVersionRepository versionRepo,
                        StationRepository stationRepo,
                        StationAliasRepository aliasRepo,
                        LineRepository lineRepo,
                        LineStationRepository lineStationRepo) {
        this.cityRepo = cityRepo;
        this.versionRepo = versionRepo;
        this.stationRepo = stationRepo;
        this.aliasRepo = aliasRepo;
        this.lineRepo = lineRepo;
        this.lineStationRepo = lineStationRepo;
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        Optional<City> existingCity = cityRepo.findByName(CITY_NAME);
        if (existingCity.isPresent()
                && versionRepo.existsByCityIdAndLabel(existingCity.get().getId(), VERSION_LABEL)) {
            log.info("v1 already imported for {}, skipping", CITY_NAME);
            return;
        }

        City city = existingCity.orElseGet(() -> cityRepo.save(new City(CITY_NAME)));
        log.info("City ready: {} (id={})", city.getName(), city.getId());

        PlanVersion version = versionRepo.save(new PlanVersion(
                city,
                VERSION_LABEL,
                PlanVersion.Status.PUBLISHED,
                PlanVersion.Origin.OFFICIAL,
                SOURCE_URL,
                CAPTURED_ON,
                "Imported from v1_data.csv; AMRC table vs text discrepancies noted in row notes. "
                        + "Lengths: I=34.40, II=5.07, III=6.75, IV=30.67 km."
        ));

        // Line metadata from AMRC table (code -> name, length)
        Map<String, String[]> lineMeta = Map.of(
                "I",   new String[]{"Steel Plant to Kommadi Junction", "34.40"},
                "II",  new String[]{"Gurudwara to Old Post Office", "5.07"},
                "III", new String[]{"Tadichetlapalem to Chinna Waltair", "6.75"},
                "IV",  new String[]{"Kommadi Junction to Bhogapuram International Airport", "30.67"}
        );

        Map<String, Line> linesByCode = new HashMap<>();
        for (Map.Entry<String, String[]> e : lineMeta.entrySet()) {
            String code = e.getKey();
            String[] meta = e.getValue();
            Line line = new Line(version, code, meta[0], new BigDecimal(meta[1]));
            linesByCode.put(code, lineRepo.save(line));
        }
        log.info("Lines created: {}", linesByCode.size());

        List<CsvRow> rows = readCsv();

        // Pass 1: create all canonical stations (rows with empty alias_of)
        Map<String, Station> stationByNormalized = new HashMap<>();
        for (CsvRow r : rows) {
            if (!r.aliasOf.isEmpty()) continue; // skip alias rows in pass 1
            String norm = normalize(r.stationName);
            stationByNormalized.computeIfAbsent(norm, n -> {
                Station s = new Station(city, r.stationName, n);
                return stationRepo.save(s);
            });
        }
        log.info("Stations created: {}", stationByNormalized.size());

        // Pass 2: aliases + line_stations
        int aliasCount = 0;
        int lsCount = 0;
        for (CsvRow r : rows) {
            Station station;
            if (!r.aliasOf.isEmpty()) {
                String targetNorm = normalize(r.aliasOf);
                station = stationByNormalized.get(targetNorm);
                if (station == null) {
                    throw new IllegalStateException("Alias target not found: " + r.aliasOf
                            + " for row " + r.lineCode + "#" + r.sequence);
                }
                if (!aliasRepo.existsByStationIdAndAliasName(station.getId(), r.stationName)) {
                    aliasRepo.save(new StationAlias(station, r.stationName));
                    aliasCount++;
                }
            } else {
                station = stationByNormalized.get(normalize(r.stationName));
            }

            Line line = linesByCode.get(r.lineCode);
            if (line == null) {
                throw new IllegalStateException("Unknown line code: " + r.lineCode);
            }
            if (lineStationRepo.existsByLineIdAndSequenceNo(line.getId(), r.sequence)) {
                log.warn("LineStation already exists: line={} seq={}, skipping", r.lineCode, r.sequence);
                continue;
            }

            LineStation ls = new LineStation(line, station, r.sequence, parseConfidence(r.confidence));
            lineStationRepo.save(ls);
            lsCount++;
        }

        log.info("Imported city={}, version={}, lines={}, stations={}, aliases={}, line_stations={}",
                city.getName(), VERSION_LABEL, linesByCode.size(),
                stationByNormalized.size(), aliasCount, lsCount);
    }

    private List<CsvRow> readCsv() throws Exception {
        ClassPathResource resource = new ClassPathResource(CSV_PATH);
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
            return reader.lines()
                    .skip(1) // header
                    .filter(line -> !line.isBlank())
                    .map(this::parseLine)
                    .collect(Collectors.toList());
        }
    }

    private CsvRow parseLine(String line) {
        // Our CSV has 11 columns; notes may contain commas? We wrote notes without commas,
        // but split with limit -1 and check count.
        String[] parts = line.split(",", -1);
        if (parts.length < 11) {
            throw new IllegalStateException("Bad CSV row (expected 11 cols, got "
                    + parts.length + "): " + line);
        }
        CsvRow r = new CsvRow();
        r.city = parts[0].trim();
        r.versionLabel = parts[1].trim();
        r.lineCode = parts[2].trim();
        r.sequence = Integer.parseInt(parts[3].trim());
        r.stationName = parts[4].trim();
        r.aliasOf = parts[5].trim();
        r.origin = parts[6].trim();
        r.sourceUrl = parts[7].trim();
        r.capturedOn = parts[8].trim();
        r.confidence = parts[9].trim();
        r.notes = parts.length > 10 ? parts[10].trim() : "";
        return r;
    }

    private String normalize(String name) {
        return name.trim().toLowerCase().replaceAll("\\s+", " ");
    }

    private Confidence parseConfidence(String c) {
        try {
            return Confidence.valueOf(c.toUpperCase());
        } catch (Exception e) {
            return Confidence.MEDIUM;
        }
    }

    private static class CsvRow {
        String city;
        String versionLabel;
        String lineCode;
        int sequence;
        String stationName;
        String aliasOf;
        String origin;
        String sourceUrl;
        String capturedOn;
        String confidence;
        String notes;
    }
}