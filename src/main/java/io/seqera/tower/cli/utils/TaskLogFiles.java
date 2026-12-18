/*
 * Copyright 2021-2026, Seqera.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.seqera.tower.cli.utils;

import io.seqera.tower.ApiResponse;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * The task files Platform serves through its task download endpoint, and how it serves them.
 */
public final class TaskLogFiles {

    /** Fusion's log. Platform serves it as published: {@code application/gzip} when Fusion compressed it. */
    public static final String FUSION_LOG = ".fusion.log";

    /** Fusion's tracer log, present when the tracer ran and logged something. */
    public static final String FUSION_TRACER_LOG = ".fusion/tracer.log";

    /** Fusion Snapshots' log, present when snapshots were enabled. */
    public static final String FUSION_SNAPSHOTS_LOG = ".fusion/snapshots.log";

    /** The Fusion logs of a task, in the order they are collected. */
    public static final List<String> FUSION_LOGS = List.of(FUSION_LOG, FUSION_TRACER_LOG, FUSION_SNAPSHOTS_LOG);

    private TaskLogFiles() {
    }

    /**
     * @return whether Platform served the file gzip-compressed, by its content type or, failing that, its first bytes
     */
    public static boolean isGzip(ApiResponse<?> response, File file) throws IOException {
        return isGzip(response) || hasGzipMagic(file);
    }

    /**
     * @return whether Platform served the file gzip-compressed, as it does for a {@code .fusion.log} that Fusion compressed
     */
    public static boolean isGzip(ApiResponse<?> response) {
        Map<String, List<String>> headers = response.getHeaders();
        if (headers == null) {
            return false;
        }
        return headers.entrySet().stream()
                .filter(e -> "content-type".equalsIgnoreCase(e.getKey()) && e.getValue() != null)
                .flatMap(e -> e.getValue().stream())
                .anyMatch(value -> value != null && value.trim().toLowerCase(Locale.ROOT).startsWith("application/gzip"));
    }

    private static boolean hasGzipMagic(File file) throws IOException {
        if (file == null || file.length() < 2) {
            return false;
        }
        try (InputStream in = Files.newInputStream(file.toPath())) {
            return in.read() == 0x1f && in.read() == 0x8b;
        }
    }

    /**
     * Replaces a gzip file with its decompressed content.
     *
     * @param file the compressed file, deleted once decompressed
     * @return a new temporary file holding the decompressed content
     */
    public static File gunzip(File file) throws IOException {
        File plain = Files.createTempFile("tw-task-log-", ".txt").toFile();
        plain.deleteOnExit();
        try (InputStream in = new GZIPInputStream(Files.newInputStream(file.toPath()));
             OutputStream out = Files.newOutputStream(plain.toPath())) {
            in.transferTo(out);
        }
        Files.deleteIfExists(file.toPath());
        return plain;
    }
}
