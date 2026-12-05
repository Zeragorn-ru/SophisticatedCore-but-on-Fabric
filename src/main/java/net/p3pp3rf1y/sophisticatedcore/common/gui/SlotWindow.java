package net.p3pp3rf1y.sophisticatedcore.common.gui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Immutable set of slot indices stored as sorted, non-overlapping, non-adjacent half-open ranges [start, end). */
public final class SlotWindow {
	public static final SlotWindow EMPTY = new SlotWindow(new int[0]);

	private final int[] ranges;

	private SlotWindow(int[] ranges) {
		this.ranges = ranges;
	}

	/**
	 * Builds a window from flat [start0, end0, start1, end1, ...] ranges, clamping to [0, max) and dropping slots beyond maxSlots in total.
	 */
	public static SlotWindow of(int[] flat, int max, int maxSlots) {
		List<int[]> list = new ArrayList<>();
		for (int i = 0; i + 1 < flat.length; i += 2) {
			int start = Math.max(0, flat[i]);
			int end = Math.min(max, flat[i + 1]);
			if (end > start) {
				list.add(new int[] {start, end});
			}
		}
		list.sort((a, b) -> Integer.compare(a[0], b[0]));
		List<int[]> merged = new ArrayList<>();
		int total = 0;
		for (int[] range : list) {
			int[] last = merged.isEmpty() ? null : merged.getLast();
			if (last != null && range[0] <= last[1]) {
				total += Math.max(0, range[1] - last[1]);
				last[1] = Math.max(last[1], range[1]);
			} else {
				merged.add(new int[] {range[0], range[1]});
				total += range[1] - range[0];
			}
		}
		// enforce the total cap by truncating trailing ranges
		int allowed = maxSlots;
		int[] out = new int[merged.size() * 2];
		int n = 0;
		for (int[] range : merged) {
			if (allowed <= 0) {
				break;
			}
			int end = Math.min(range[1], range[0] + allowed);
			out[n++] = range[0];
			out[n++] = end;
			allowed -= end - range[0];
		}
		return new SlotWindow(Arrays.copyOf(out, n));
	}

	public static SlotWindow ofIndices(int[] sortedIndices) {
		int[] flat = new int[sortedIndices.length * 2];
		for (int i = 0; i < sortedIndices.length; i++) {
			flat[i * 2] = sortedIndices[i];
			flat[i * 2 + 1] = sortedIndices[i] + 1;
		}
		return of(flat, Integer.MAX_VALUE, Integer.MAX_VALUE);
	}

	public int[] ranges() {
		return ranges.clone();
	}

	public int rangeCount() {
		return ranges.length / 2;
	}

	public int rangeStart(int i) {
		return ranges[i * 2];
	}

	public int rangeEnd(int i) {
		return ranges[i * 2 + 1];
	}

	public boolean isEmpty() {
		return ranges.length == 0;
	}

	public boolean contains(int index) {
		for (int i = 0; i < ranges.length; i += 2) {
			if (index < ranges[i]) {
				return false;
			}
			if (index < ranges[i + 1]) {
				return true;
			}
		}
		return false;
	}

	public int size() {
		int size = 0;
		for (int i = 0; i < ranges.length; i += 2) {
			size += ranges[i + 1] - ranges[i];
		}
		return size;
	}

	public SlotWindow union(SlotWindow other) {
		int[] flat = Arrays.copyOf(ranges, ranges.length + other.ranges.length);
		System.arraycopy(other.ranges, 0, flat, ranges.length, other.ranges.length);
		return of(flat, Integer.MAX_VALUE, Integer.MAX_VALUE);
	}

	/** Runs of indices that are in this window but not in the other, as flat [start, end, ...]. */
	public SlotWindow minus(SlotWindow other) {
		List<Integer> out = new ArrayList<>();
		for (int i = 0; i < ranges.length; i += 2) {
			int start = ranges[i];
			int end = ranges[i + 1];
			int cursor = start;
			for (int j = 0; j < other.ranges.length && cursor < end; j += 2) {
				int os = other.ranges[j];
				int oe = other.ranges[j + 1];
				if (oe <= cursor) {
					continue;
				}
				if (os >= end) {
					break;
				}
				if (os > cursor) {
					out.add(cursor);
					out.add(os);
				}
				cursor = Math.max(cursor, oe);
			}
			if (cursor < end) {
				out.add(cursor);
				out.add(end);
			}
		}
		return new SlotWindow(out.stream().mapToInt(Integer::intValue).toArray());
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof SlotWindow w && Arrays.equals(ranges, w.ranges);
	}

	@Override
	public int hashCode() {
		return Arrays.hashCode(ranges);
	}

	@Override
	public String toString() {
		return Arrays.toString(ranges);
	}
}
