package com.hcl.vms.core.memory;

import com.hcl.vms.core.constant.Constants;
import com.hcl.vms.core.util.ValidationSupport;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Bounded, 30-day-purged visitor ID image buffer (NFR-P1).
 *
 * <p><strong>Memory Pitfall Corrected:</strong> Retaining visitor ID {@code byte[]} payloads in an
 * unbounded {@code HashMap} or {@code static List} leaks heap memory indefinitely as walk-ins grow.
 * This class enforces (1) an explicit capacity cap with oldest-entry eviction, (2) 30-day expiration
 * purging via {@link Iterator#remove()}, and (3) zeroing/clearing removed buffer references so
 * the JVM garbage collector can reclaim heap arrays promptly.
 */
public class VisitorIdRetentionBuffer {

    private final int maxEntries;
    private final Map<Long, StoredIdImage> retainedImages;

    public VisitorIdRetentionBuffer(int maxEntries) {
        if (maxEntries <= 0) {
            throw new IllegalArgumentException("maxEntries must be positive");
        }
        this.maxEntries = maxEntries;
        // LinkedHashMap in insertion order with bounded eviction avoids unbounded heap growth
        this.retainedImages = new LinkedHashMap<>(16, 0.75f, false) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<Long, StoredIdImage> eldest) {
                if (size() > VisitorIdRetentionBuffer.this.maxEntries) {
                    eldest.getValue().wipePayload();
                    return true;
                }
                return false;
            }
        };
    }

    public void store(long visitorId, byte[] imageBytes, LocalDateTime capturedAt) {
        ValidationSupport.requirePositiveId(visitorId, "visitorId");
        ValidationSupport.requireNonNullValue(imageBytes, "imageBytes");
        ValidationSupport.requireNonNullValue(capturedAt, "capturedAt");

        byte[] defensiveCopy = Arrays.copyOf(imageBytes, imageBytes.length);
        StoredIdImage previous = retainedImages.put(visitorId, new StoredIdImage(defensiveCopy, capturedAt));
        if (previous != null) {
            previous.wipePayload();
        }
    }

    public boolean containsImage(long visitorId) {
        return retainedImages.containsKey(visitorId);
    }

    public int currentCount() {
        return retainedImages.size();
    }

    public long totalRetainedBytes() {
        long total = 0L;
        for (StoredIdImage img : retainedImages.values()) {
            total += img.byteLength();
        }
        return total;
    }

    /**
     * NFR-P1: Safely purges visitor ID images older than {@link Constants#ID_IMAGE_RETENTION_DAYS} (30 days)
     * and wipes byte array payloads to release heap memory cleanly.
     */
    public int purgeExpiredImages(LocalDateTime referenceTime) {
        ValidationSupport.requireNonNullValue(referenceTime, "referenceTime");
        int purged = 0;
        Iterator<Map.Entry<Long, StoredIdImage>> iterator = retainedImages.entrySet().iterator();
        while (iterator.hasNext()) {
            StoredIdImage entry = iterator.next().getValue();
            LocalDateTime expiryTime = entry.capturedAt.plusDays(Constants.ID_IMAGE_RETENTION_DAYS);
            if (!referenceTime.isBefore(expiryTime)) {
                entry.wipePayload();
                iterator.remove();
                purged++;
            }
        }
        return purged;
    }

    private static final class StoredIdImage {
        private byte[] payload;
        private final LocalDateTime capturedAt;

        private StoredIdImage(byte[] payload, LocalDateTime capturedAt) {
            this.payload = payload;
            this.capturedAt = capturedAt;
        }

        private int byteLength() {
            return payload == null ? 0 : payload.length;
        }

        private void wipePayload() {
            if (payload != null) {
                Arrays.fill(payload, (byte) 0);
                payload = null;
            }
        }
    }
}
