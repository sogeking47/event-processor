package com.eventprocessor.collector;

import com.eventprocessor.model.Event;
import com.eventprocessor.model.EventAggregate;
import org.junit.jupiter.api.Test;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class StatsCollectorTest {

  private final StatCollector collector = new StatCollector();

  @Test
  void singleEvent() {
    EventAggregate result = Stream.of(new Event("car-1", 1000L, 25.0)).collect(collector);

    assertEquals(1, result.count());
    assertEquals(1000L, result.minTimestamp());
    assertEquals(1000L, result.maxTimestamp());
    assertEquals(25.0, result.mean(), 0.0001);
  }

  @Test
  void multipleEvents() {
    EventAggregate result =
        Stream.of(
                new Event("car-1", 1000L, 10.0),
                new Event("car-1", 3000L, 30.0),
                new Event("car-1", 2000L, 20.0))
            .collect(collector);

    assertEquals(3, result.count());
    assertEquals(1000L, result.minTimestamp());
    assertEquals(3000L, result.maxTimestamp());
    assertEquals(20.0, result.mean(), 0.0001);
  }

  @Test
  void emptyStream() {
    EventAggregate result = Stream.<Event>empty().collect(collector);

    assertEquals(0, result.count());
    assertEquals(0.0, result.mean(), 0.0001);
  }

  @Test
  void combinerMergesCorrectly() {
    // simulating what happens in parallel — two partial results merged
    RunningStats left = new RunningStats();
    left.accumulate(1000L, 10.0);
    left.accumulate(2000L, 20.0);

    RunningStats right = new RunningStats();
    right.accumulate(3000L, 30.0);

    left.merge(right);

    assertEquals(3, left.count);
    assertEquals(1000L, left.minTimestamp);
    assertEquals(3000L, left.maxTimestamp);
    assertEquals(60.0, left.sum, 0.0001);
  }
}
