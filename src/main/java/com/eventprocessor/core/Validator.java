package com.eventprocessor.core;

import com.eventprocessor.model.Event;

public class Validator {
  public boolean isValid(Event event) {
    if (event == null) return false;
    if (event.id() == null || event.id().isBlank()) return false;
    if (Double.isNaN(event.value())) return false;
    if (event.value() < 0) return false;
    return true;
  }
}
