package com.eventprocessor.core;

import com.eventprocessor.collector.StatCollector;
import com.eventprocessor.model.Event;
import com.eventprocessor.model.EventAggregate;

import java.util.Collections;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class Aggregator {

  private final boolean parallel;

  public Aggregator() {
    this(true);
  }

  public Aggregator(boolean parallel) {
    this.parallel = parallel;
  }

  public Map<String, EventAggregate> process(Stream<Event> events) {

    if (events == null) {
      return Collections.emptyMap();
    }
    Validator validator = new Validator();
    Deduplicator deduplicator = new Deduplicator();

    Stream<Event> pipeline = parallel ? events.parallel() : events;

    Map<String, EventAggregate> result =
        pipeline
            .filter(validator::isValid)
            .filter(deduplicator::isNotDuplicate)
            .collect(Collectors.groupingBy(Event::id, new StatCollector()));

    return Collections.unmodifiableMap(result);
  }
}
