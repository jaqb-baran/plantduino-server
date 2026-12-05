package pl.baran.service.chart;

import jakarta.inject.Singleton;
import pl.baran.exception.BadRequesException;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Singleton
public class ReadingMatchingStrategies {

    private final Map<String, ReadingMatchingStrategy> strategiesByName;

    public ReadingMatchingStrategies(List<ReadingMatchingStrategy> strategies) {
        this.strategiesByName = strategies.stream()
                .collect(Collectors.toUnmodifiableMap(strategy -> strategy.name().toLowerCase(Locale.ROOT), Function.identity()));
    }

    public ReadingMatchingStrategy resolve(String name) {
        if (name == null || name.isBlank()) {
            return strategiesByName.get(ClosestReadingMatchingStrategy.NAME);
        }
        ReadingMatchingStrategy strategy = strategiesByName.get(name.trim().toLowerCase(Locale.ROOT));
        if (strategy == null) {
            throw new BadRequesException("Unknown matching strategy: " + name + ". Available: " + strategiesByName.keySet().stream().sorted().toList());
        }
        return strategy;
    }
}
