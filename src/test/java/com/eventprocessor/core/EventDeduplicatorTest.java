package com.eventprocessor.core;

import com.eventprocessor.core.Deduplicator;
import com.eventprocessor.model.Event;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EventDeduplicatorTest {

  private Deduplicator deduplicator;

  @BeforeEach
  void setUp() {
    deduplicator = new Deduplicator();
  }

  @Test
  void firstEventIsNotDuplicate() {
    Event event = new Event("car-1", 1000L, 25.0);
    assertTrue(deduplicator.isNotDuplicate(event));
  }

  @Test
  void sameIdAndTimestampIsDuplicate() {
    Event first = new Event("car-1", 1000L, 25.0);
    Event duplicate = new Event("car-1", 1000L, 99.0); // different value, still a duplicate

    assertTrue(deduplicator.isNotDuplicate(first));
    assertFalse(deduplicator.isNotDuplicate(duplicate));
  }

  @Test
  void sameIdDifferentTimestampIsNotDuplicate() {
    Event first = new Event("car-1", 1000L, 25.0);
    Event second = new Event("car-1", 2000L, 30.0);

    assertTrue(deduplicator.isNotDuplicate(first));
    assertTrue(deduplicator.isNotDuplicate(second));
  }

  @Test
  void differentIdSameTimestampIsNotDuplicate() {
    Event first = new Event("car-1", 1000L, 25.0);
    Event second = new Event("car-2", 1000L, 30.0);

    assertTrue(deduplicator.isNotDuplicate(first));
    assertTrue(deduplicator.isNotDuplicate(second));
  }

  @Test
  void resetClearsPreviousState() {
    Event event = new Event("car-1", 1000L, 25.0);
    deduplicator.isNotDuplicate(event);

    deduplicator.reset();

    assertTrue(deduplicator.isNotDuplicate(event)); // should pass again after reset
  }
}
