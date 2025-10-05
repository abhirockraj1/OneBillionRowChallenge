import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collector;
import java.util.stream.Collectors;

// MeasurementAggregator class (Correct)
class MeasurementAggregator {
    private float min = Float.POSITIVE_INFINITY;
    private float max = Float.NEGATIVE_INFINITY;
    private float sum = 0;
    private long count = 0;

    // The add method is now synchronized to prevent data races
    // when multiple threads try to update the same aggregator object.
    public synchronized void add(float temperature) {
        min =  Math.min(min, temperature);
        max =  Math.max(max,temperature);
        sum =  sum + temperature;
        count++;
    }

    // Merge doesn't need to be synchronized if only called by the Combiner
    public MeasurementAggregator merge(MeasurementAggregator other) {
        this.min = Math.min(this.min, other.min);
        this.max = Math.max(this.max, other.max);
        this.sum = this.sum + other.sum;
        this.count = this.count + other.count;
        return this;
    }

    @Override
    public String toString() {
        if (count == 0) {
            return String.format("NaN/NaN/NaN/0");
        }
        return String.format("%.2f/%.2f/%.2f/%d", min, (sum / count), max, count);
    }
}

public class oneBLogic {

    public static void main(String[] args) throws IOException {
        long startTime = System.currentTimeMillis();
        String fileName = "D:\\OneBillionRowJava\\src\\main\\resources\\weather_stations.csv";

        // We use TreeMap::new in the supplier, but rely on the CONCURRENT characteristic
        // and synchronized 'add' to handle thread safety.
        TreeMap<String, MeasurementAggregator> results = Files.lines(Path.of(fileName))
                .parallel()
                .map(line -> {
                    int semicolonIndex = line.indexOf(';');
                    String station = line.substring(0, semicolonIndex);
                    float temperature = Float.parseFloat(line.substring(semicolonIndex + 1));
                    return new AbstractMap.SimpleEntry<>(station, temperature);
                })
                .collect(
                        Collector.of(
                                // 1. Supplier: Initializes the mutable container (TreeMap)
                                TreeMap::new,

                                // 2. Accumulator: Thread-safe access via map methods and synchronized 'add'
                                (map, entry) -> {
                                    String station = entry.getKey();
                                    float temperature = entry.getValue();

                                    // computeIfAbsent handles map structure concurrency,
                                    // and the synchronized 'add' handles the value concurrency.
                                    map.computeIfAbsent(station, k -> new MeasurementAggregator())
                                            .add(temperature);
                                },

                                // 3. Combiner: Merges the results of two parallel maps
                                (map1, map2) -> {
                                    map2.forEach((station, agg2) ->
                                            map1.merge(station, agg2, MeasurementAggregator::merge)
                                    );
                                    return map1;
                                },
                                // MUST be CONCURRENT for this pattern to work effectively in parallel
                                Collector.Characteristics.CONCURRENT
                        )
                );

        long endTime = System.currentTimeMillis();

        System.out.println(results);
        System.out.println("Processing time: " + (endTime - startTime) + "ms");
    }
}