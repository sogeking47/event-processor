package com.eventprocessor.core;

import com.eventprocessor.core.Validator;
import com.eventprocessor.model.Event;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class EventValidatorTest {
  private final Validator validator = new Validator();

  @Test
  void validEvent() {
    Event event = new Event("car-1", 1000L, 25.0);
    assertTrue(validator.isValid(event));
  }

  @Test
  void nullEvent() {
    assertFalse(validator.isValid(null));
  }

  @Test
  void nullId() {
    Event event = new Event(null, 1000L, 25.0);
    assertFalse(validator.isValid(event));
  }

  @Test
  void emptyId() {
    Event event = new Event("", 1000L, 25.0);
    assertFalse(validator.isValid(event));
  }

  @Test
  void blankId() {
    Event event = new Event("   ", 1000L, 25.0);
    assertFalse(validator.isValid(event));
  }

  @Test
  void nanValue() {
    Event event = new Event("car-1", 1000L, Double.NaN);
    assertFalse(validator.isValid(event));
  }

  @Test
  void negativeValue() {
    Event event = new Event("car-1", 1000L, -5.0);
    assertFalse(validator.isValid(event));
  }

  @Test
  void zeroValueIsValid() {
    Event event = new Event("car-1", 1000L, 0.0);
    assertTrue(validator.isValid(event));
  }
}
