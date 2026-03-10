package com.eventprocessor.core;

import com.eventprocessor.model.Event;
import com.eventprocessor.model.EventAggregate;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class ConcurrencyTest {

  @Test
  void parallelAndSequentialProduceSameResult() {
    List<Event> events = generateLargeDataset(100_000, 50);

    Aggregator sequential = new Aggregator(false);
    Aggregator parallel = new Aggregator(true);

    Map<String, EventAggregate> seqResult = sequential.process(events.stream());
    Map<String, EventAggregate> parResult = parallel.process(events.stream());

    assertEquals(seqResult.size(), parResult.size());

    for (String id : seqResult.keySet()) {
      EventAggregate seqStats = seqResult.get(id);
      EventAggregate parStats = parResult.get(id);

      assertNotNull(parStats, "Missing key in parallel result: " + id);
      assertEquals(seqStats.count(), parStats.count(), "Count mismatch for " + id);
      assertEquals(seqStats.minTimestamp(), parStats.minTimestamp(), "Min mismatch for " + id);
      assertEquals(seqStats.maxTimestamp(), parStats.maxTimestamp(), "Max mismatch for " + id);
      assertEquals(seqStats.mean(), parStats.mean(), 0.0001, "Mean mismatch for " + id);
    }
  }

  @Test
  void largeDatasetDoesNotThrowOOM() {
    // 1 million events, 100 unique IDs — should not run out of memory
    List<Event> events = generateLargeDataset(1_000_000, 100);
    Aggregator aggregator = new Aggregator(true);

    Map<String, EventAggregate> result = aggregator.process(events.stream());

    assertFalse(result.isEmpty());
    assertEquals(100, result.size());
  }

  private List<Event> generateLargeDataset(int totalEvents, int uniqueIds) {
    List<Event> events = new ArrayList<>();
    Random random = new Random(42);

    for (int i = 0; i < totalEvents; i++) {
      String id = "sensor-" + (i % uniqueIds);
      long timestamp = i;
      double value = random.nextDouble() * 100;
      events.add(new Event(id, timestamp, value));
    }

    return events;
  }
}
