package com.eventprocessor.model;

public record EventAggregate(Long count, long minTimestamp, long maxTimestamp, double mean) {

  @Override
  public String toString() {
    return "EventStatistics{"
        + "count="
        + count
        + ", minTimestamp="
        + minTimestamp
        + ", maxTimestamp="
        + maxTimestamp
        + ", mean="
        + String.format("%.4f", mean)
        + '}';
  }
}
