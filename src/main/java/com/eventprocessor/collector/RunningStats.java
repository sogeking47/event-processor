package com.eventprocessor.collector;

public class RunningStats {

  long count = 0;
  long minTimestamp = Long.MAX_VALUE;
  long maxTimestamp = Long.MIN_VALUE;
  double sum = 0.0;

  void accumulate(long timestamp, double value) {
    count++;
    sum += value;
    if (timestamp < minTimestamp) minTimestamp = timestamp;
    if (timestamp > maxTimestamp) maxTimestamp = timestamp;
  }

  void merge(RunningStats runningStats) {
    count += runningStats.count;
    sum += runningStats.sum;
    if (runningStats.minTimestamp < minTimestamp) minTimestamp = runningStats.minTimestamp;
    if (runningStats.maxTimestamp > maxTimestamp) maxTimestamp = runningStats.maxTimestamp;
  }
}
