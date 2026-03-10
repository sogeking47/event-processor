package com.eventprocessor.core;

import com.eventprocessor.model.Event;
import com.eventprocessor.model.EventKey;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class Deduplicator {

  private final Set<EventKey> seenEvent = ConcurrentHashMap.newKeySet();

  public boolean isNotDuplicate(Event event) {
    return seenEvent.add(new EventKey(event.id(), event.timestamp()));
  }

  public void reset() {
    seenEvent.clear();
  }
}
