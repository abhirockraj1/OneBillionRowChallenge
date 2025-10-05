import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;

class MeasurementAggregator2 {
    private float min = Float.POSITIVE_INFINITY;
    private float max = Float.NEGATIVE_INFINITY;
    private float sum = 0;
    private long count = 0;


    public void add(Float temperature) {
        min = Math.min(min, temperature);
        max = Math.max(max,temperature);
        sum = sum + temperature;
        count++;
    }
    public MeasurementAggregator2 merge(MeasurementAggregator2 other) {
        this.min = Math.min(this.min, other.min);
        this.max = Math.max(this.max, other.max);
        this.sum = this.sum + other.sum;
        this.count = this.count + other.count;
        return this;
    }
    //@Override
    //public String toString() {
    //    return String.format("%.2f/%.2f/%.2f/%d", min, (sum / count), max, count);
    //    }

    }

public class HomeGrownLogic {
    public static void main(String[] args) throws IOException {
        long startTime = System.currentTimeMillis();
        String fileName = "D:\\OneBillionRowJava\\src\\main\\resources\\weather_stations.csv"; // Path to the 1 billion row file
        TreeMap<String, MeasurementAggregator2> results = Files.lines(Path.of(fileName)) // Read lines lazily
                .parallel() // Process in parallel
                .map(line -> {
                    int semicolonIndex = line.indexOf(';');
                    String station = line.substring(0, semicolonIndex);
                    float temperature = Float.parseFloat(line.substring(semicolonIndex + 1));
                    return new AbstractMap.SimpleEntry<>(station, temperature);
                })
                .collect(
                        Collectors.toMap(
                                Map.Entry::getKey,
                                entry -> {
                                    MeasurementAggregator2 agg = new MeasurementAggregator2();
                                    agg.add(entry.getValue());
                                    return agg;
                                },
                                MeasurementAggregator2::merge,
                                TreeMap::new
                        )
                );
        long endTime = System.currentTimeMillis();
        System.out.println(results);
        System.out.println("Processing time: " + (endTime - startTime) + "ms");
            }
    }



