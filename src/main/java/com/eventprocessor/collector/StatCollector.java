package com.eventprocessor.collector;

import com.eventprocessor.model.Event;
import com.eventprocessor.model.EventAggregate;

import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collector;

public class StatCollector implements Collector<Event, RunningStats, EventAggregate> {
  @Override
  public Supplier<RunningStats> supplier() {
    return RunningStats::new;
  }

  @Override
  public BiConsumer<RunningStats, Event> accumulator() {
    return (stats, event) -> stats.accumulate(event.timestamp(), event.value());
  }

  @Override
  public BinaryOperator<RunningStats> combiner() {
    return (left, right) -> {
      left.merge(right);
      return left;
    };
  }

  @Override
  public Function<RunningStats, EventAggregate> finisher() {
    return stats -> {
      if (stats.count == 0) {
        return new EventAggregate(0L, 0, 0, 0.0);
      }
      return new EventAggregate(
          stats.count, stats.minTimestamp, stats.maxTimestamp, stats.sum / stats.count);
    };
  }

  @Override
  public Set<Characteristics> characteristics() {
    return Set.of(Characteristics.UNORDERED);
  }
}
