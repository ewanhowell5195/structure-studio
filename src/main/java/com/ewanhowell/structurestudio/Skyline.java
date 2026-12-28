package com.ewanhowell.structurestudio;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

final class Skyline {
  record Rect(int width, int depth) {}

  record Spot(int x, int z) {}

  record Packing(Rect size, List<Spot> spots) {}

  private record Segment(int x, int z, int width) {
    int right() {
      return x + width;
    }
  }

  static Packing pack(List<Rect> rects) {
    int width = targetWidth(rects);
    List<Segment> segments = List.of(new Segment(0, 0, width));
    List<Spot> spots = new ArrayList<>();
    int maxX = 0;
    int maxZ = 0;
    for (Rect rect : rects) {
      Spot spot = lowestSpot(segments, rect, width);
      spots.add(spot);
      segments = raise(segments, spot, rect);
      maxX = Math.max(maxX, spot.x() + rect.width());
      maxZ = Math.max(maxZ, spot.z() + rect.depth());
    }
    return new Packing(new Rect(maxX, maxZ), spots);
  }

  private static int targetWidth(List<Rect> rects) {
    long area = 0;
    int widest = 0;
    for (Rect rect : rects) {
      area += (long) rect.width() * rect.depth();
      widest = Math.max(widest, rect.width());
    }
    return Math.max(widest, (int) Math.ceil(Math.sqrt(area)));
  }

  private static Spot lowestSpot(List<Segment> segments, Rect rect, int width) {
    Spot best = null;
    for (Segment start : segments) {
      int right = start.x() + rect.width();
      if (right > width) break;
      int z = 0;
      for (Segment segment : segments) if (segment.x() < right && segment.right() > start.x()) z = Math.max(z, segment.z());
      if (best == null || z < best.z()) best = new Spot(start.x(), z);
    }
    return best;
  }

  private static List<Segment> raise(List<Segment> segments, Spot spot, Rect rect) {
    int left = spot.x();
    int right = left + rect.width();
    List<Segment> split = new ArrayList<>();
    for (Segment segment : segments) {
      if (segment.right() <= left || segment.x() >= right) {
        split.add(segment);
        continue;
      }
      if (segment.x() < left) split.add(new Segment(segment.x(), segment.z(), left - segment.x()));
      if (segment.right() > right) split.add(new Segment(right, segment.z(), segment.right() - right));
    }
    split.add(new Segment(left, spot.z() + rect.depth(), rect.width()));
    split.sort(Comparator.comparingInt(Segment::x));
    List<Segment> merged = new ArrayList<>();
    for (Segment segment : split) {
      Segment last = merged.isEmpty() ? null : merged.getLast();
      if (last != null && last.z() == segment.z()) merged.set(merged.size() - 1, new Segment(last.x(), last.z(), last.width() + segment.width()));
      else merged.add(segment);
    }
    return merged;
  }
}
