package com.eventprocessor.core;

import com.eventprocessor.model.Event;
import com.eventprocessor.model.EventAggregate;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class EventAggregatorTest {

  private final Aggregator aggregator = new Aggregator(false); // sequential for predictable tests

    @Test
    void emptyStream() {
        Map<String, EventAggregate> result = aggregator.process(Stream.empty());
        assertTrue(result.isEmpty());
    }

    @Test
    void nullStream() {
        Map<String, EventAggregate> result = aggregator.process(null);
        assertTrue(result.isEmpty());
    }

    @Test
    void singleValidEvent() {
        Stream<Event> events = Stream.of(new Event("car-1", 1000L, 25.0));
        Map<String, EventAggregate> result = aggregator.process(events);

        assertEquals(1, result.size());
        EventAggregate stats = result.get("car-1");
        assertEquals(1, stats.count());
        assertEquals(1000L, stats.minTimestamp());
        assertEquals(1000L, stats.maxTimestamp());
        assertEquals(25.0, stats.mean(), 0.0001);
    }

    @Test
    void multipleIds() {
        Stream<Event> events = Stream.of(
                new Event("car-1", 1000L, 10.0),
                new Event("car-2", 2000L, 20.0),
                new Event("car-1", 3000L, 30.0),
                new Event("car-2", 4000L, 40.0)
        );

        Map<String, EventAggregate> result = aggregator.process(events);

        assertEquals(2, result.size());

        EventAggregate car1 = result.get("car-1");
        assertEquals(2, car1.count());
        assertEquals(1000L, car1.minTimestamp());
        assertEquals(3000L, car1.maxTimestamp());
        assertEquals(20.0, car1.mean(), 0.0001);

        EventAggregate car2 = result.get("car-2");
        assertEquals(2, car2.count());
        assertEquals(2000L, car2.minTimestamp());
        assertEquals(4000L, car2.maxTimestamp());
        assertEquals(30.0, car2.mean(), 0.0001);
    }

    @Test
    void duplicatesAreIgnored() {
        Stream<Event> events = Stream.of(
                new Event("car-1", 1000L, 10.0),
                new Event("car-1", 1000L, 99.0), // duplicate — same id + timestamp
                new Event("car-1", 2000L, 20.0)
        );

        Map<String, EventAggregate> result = aggregator.process(events);
        EventAggregate stats = result.get("car-1");

        assertEquals(2, stats.count()); // not 3
        assertEquals(15.0, stats.mean(), 0.0001); // (10 + 20) / 2, not including 99
    }

    @Test
    void invalidEventsAreDiscarded() {
        Stream<Event> events = Stream.of(
                new Event("car-1", 1000L, 10.0),
                new Event("car-1", 2000L, -5.0),    // invalid — negative
                new Event("car-1", 3000L, Double.NaN), // invalid — NaN
                new Event(null, 4000L, 20.0),          // invalid — null id
                new Event("car-1", 5000L, 30.0)
        );

        Map<String, EventAggregate> result = aggregator.process(events);
        EventAggregate stats = result.get("car-1");

        assertEquals(2, stats.count());
        assertEquals(20.0, stats.mean(), 0.0001); // (10 + 30) / 2
    }

    @Test
    void outOfOrderTimestamps() {
        Stream<Event> events = Stream.of(
                new Event("car-1", 5000L, 50.0),
                new Event("car-1", 1000L, 10.0),
                new Event("car-1", 3000L, 30.0)
        );

        Map<String, EventAggregate> result = aggregator.process(events);
        EventAggregate stats = result.get("car-1");

        assertEquals(1000L, stats.minTimestamp());
        assertEquals(5000L, stats.maxTimestamp());
    }

    @Test
    void allInvalidEventsProduceEmptyResult() {
        Stream<Event> events = Stream.of(
                new Event("car-1", 1000L, -1.0),
                new Event("car-1", 2000L, Double.NaN)
        );

        Map<String, EventAggregate> result = aggregator.process(events);
        assertTrue(result.isEmpty());
    }

    @Test
    void resultMapIsUnmodifiable() {
        Stream<Event> events = Stream.of(new Event("car-1", 1000L, 10.0));
        Map<String, EventAggregate> result = aggregator.process(events);

        assertThrows(UnsupportedOperationException.class, () -> {
            result.put("car-2", new EventAggregate(1L, 1000L, 1000L, 10.0));
        });
    }
}