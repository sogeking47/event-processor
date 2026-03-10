# Event Processing Library

A stream-based data processing library that aggregates domain events per ID.
Designed to handle large datasets efficiently without loading the entire
stream into memory, with built-in support for parallel execution.

## How to Build and Run

Requires Java 21 and Maven.
```bash
# compile and run all tests
mvn clean test

# compile only
mvn clean compile
```

## API Usage
```java
Aggregator aggregator = new Aggregator();
Stream<Event> events = getEventsFromSource();

Map<String, EventAggregate> results = aggregator.process(events);

results.forEach((id, stats) -> {
    System.out.println(id + " → count: " + stats.count() + ", mean: " + stats.mean());
});
```

Parallelism can be disabled for small datasets where thread overhead is not worth it:
```java
Aggregator sequential = new Aggregator(false);
```

## Design Decisions

### Evolution of the Approach

My initial instinct was to build this around a ConcurrentHashMap for the stats
and a ConcurrentHashSet for dedup, with the processing method manually iterating
through events and updating these shared structures. Each event would come in, get
validated, checked against the dedup set, and then the stats map would be updated
using ConcurrentHashMap.merge() or compute().

This works, but it has a problem — every single event touches the shared stats map,
meaning every thread contends on the same map entries. For IDs with high event volume,
threads would constantly fight over the same key's stats object. You either lock per
entry (still contention) or synchronize the update logic (kills parallelism).

The realization that changed my approach: Java's Collector framework solves this
naturally. With a custom Collector, each thread gets its own independent RunningStats
accumulator. Threads never share state during accumulation — they only touch each
other's results during the final combine step, which happens once per thread pair,
not once per event. This drastically reduces contention.

So the architecture shifted from "shared mutable state with concurrent access" to
"isolated accumulation with a single merge phase." The dedup set remains concurrent
since it genuinely needs to be shared across threads — there is no way to deduplicate
without a shared view of what has been seen. But the aggregation path is contention-free
by design.

### Stream-Based Processing

Events flow through a single pipeline: validation → deduplication → aggregation.
At no point is the full dataset materialized into a collection. Only the dedup set
and the per-ID statistics are held in memory, keeping space usage proportional to
the number of unique keys rather than total event count.

### Deduplication

A ConcurrentHashMap-backed Set stores (id, timestamp) pairs to identify duplicates.
The Set.add() operation is atomic — in a parallel stream, two threads encountering the
same duplicate will never both process it. A new dedup set is created per process()
call so no state leaks between invocations.

Trade-off: the dedup set grows with the number of unique (id, timestamp) pairs. For
this assignment the stream is finite, so this is acceptable. In a production system
with unbounded streams, I would consider a Bloom filter or a time-windowed eviction
strategy to bound memory.

### Custom Collector

Aggregation uses a custom java.util.stream.Collector with four components:
- **Supplier** — creates an empty mutable accumulator (RunningStats)
- **Accumulator** — folds one event into the running totals
- **Combiner** — merges two partial accumulators from different threads
- **Finisher** — converts the mutable accumulator into an immutable EventAggregate record

Sum is tracked instead of mean during accumulation. This is because means are not
associative — you cannot correctly merge two averages without knowing their counts.
Mean is computed once in the finisher as sum/count.

### Concurrency

Parallel execution is handled entirely by Java's parallel stream and the Collector
framework. The ForkJoinPool splits events across threads, each thread accumulates
into its own RunningStats instance, and the combiner merges partial results. There
is no shared mutable state in the aggregation path — only the dedup set is shared,
and it uses a concurrent data structure.

### Immutability

Event, EventKey, and EventAggregate are Java records — immutable by design. The
returned Map is wrapped in Collections.unmodifiableMap() so callers cannot mutate
the library's output. RunningStats is the only mutable class, and it is package-private
and never exposed outside the collector package.

## Complexity

**Time:** O(n) — single pass through the stream. Each event involves an O(1) hash
lookup for dedup and O(1) accumulation into running stats.

**Space:** O(k + d) where k = number of unique IDs (for the result map) and
d = number of unique (id, timestamp) pairs (for the dedup set). Not proportional
to the total event count.

## Assumptions

- The stream is finite (as stated in the requirements)
- An event is considered a duplicate if it shares both id and timestamp with a
  previously seen event, regardless of value
- Negative values are always invalid (not just NaN)
- Zero is treated as a valid value
- Null or blank IDs are treated as invalid
- For duplicate events, the first one encountered is kept (non-deterministic in
  parallel mode, which is acceptable since duplicates are logically equivalent)

## Project Structure
```
src/main/java/com/eventprocessor/
├── model/
│   ├── Event.java              — input event record
│   ├── EventKey.java           — composite key for deduplication
│   └── EventAggregate.java     — immutable aggregation result
├── core/
│   ├── Aggregator.java         — public API
│   ├── Validator.java          — validation rules
│   └── Deduplicator.java       — thread-safe dedup filter
└── collector/
    ├── RunningStats.java       — mutable accumulator (package-private)
    └── StatCollector.java      — custom Collector implementation

src/test/java/com/eventprocessor/
├── core/
│   ├── EventAggregatorTest.java    — end-to-end pipeline tests
│   ├── EventValidatorTest.java     — validation edge cases
│   ├── EventDeduplicatorTest.java  — dedup logic tests
│   └── ConcurrencyTest.java       — parallel vs sequential correctness
└── collector/
    └── StatsCollectorTest.java     — collector and combiner tests
```

## Future Improvements

- Windowed deduplication with TTL-based eviction for unbounded streams
- Configurable validation rules via a predicate chain
- Metrics and observability hooks (event counts, processing time, discard rate)
- Bloom filter option for memory-bounded probabilistic dedup