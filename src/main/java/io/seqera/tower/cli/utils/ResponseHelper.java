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

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.io.JsonEOFException;
import io.seqera.tower.ApiException;
import io.seqera.tower.cli.Tower;
import io.seqera.tower.cli.commands.enums.OutputType;
import io.seqera.tower.cli.exceptions.ApiExceptionMessage;
import io.seqera.tower.cli.exceptions.ShowUsageException;
import io.seqera.tower.cli.exceptions.StatusCheckFailedException;
import io.seqera.tower.cli.exceptions.TowerException;
import io.seqera.tower.cli.exceptions.TowerRuntimeException;
import io.seqera.tower.cli.responses.Response;
import picocli.CommandLine;

import javax.ws.rs.ProcessingException;
import java.io.PrintWriter;
import java.nio.file.NoSuchFileException;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import static io.seqera.tower.cli.utils.JsonHelper.parseJson;
import static io.seqera.tower.cli.utils.JsonHelper.prettyJson;

public class ResponseHelper {

    // Covers a backend incident window (e.g. a DB pool exhaustion) without polling a dead server forever
    private static final Duration MAX_FAILING_POLLS = Duration.ofMinutes(10);

    private ResponseHelper() {
    }

    public static int outputFormat(PrintWriter out, Response response, OutputType outputType) throws JsonProcessingException {
        if (outputType == OutputType.json) {
            out.println(prettyJson(response.getJSON()));
        } else {
            response.toString(out);
        }
        return response.getExitCode();
    }

    public static void errorMessage(Tower app, Exception e) {
        errorMessage(app.getErr(), e);
    }

    public static void errorMessage(PrintWriter err, Exception e) {

        if (e instanceof ShowUsageException) {

            String message = e.getMessage();
            if(message != null && !message.trim().equals("")) {
                err.append(CommandLine.Help.Ansi.AUTO.string((String.format("%n@|bold,red ERROR:|@ @|red %s|@%n", message))));
            }
            ((ShowUsageException)e).getSpecs().commandLine().usage(err);

            return;
        }

        if (e instanceof TowerRuntimeException) {
            print(err, e.getMessage());
            return;
        }

        if (e instanceof TowerException) {
            print(err, e.getMessage());
            return;
        }

        if (e instanceof NoSuchFileException) {
            print(err, String.format("File not found. %s", e.getMessage()));
            return;
        }

        if (e instanceof ApiException) {
            ApiException ex = (ApiException) e;
            switch (ex.getCode()) {
                case 401:
                    print(err, "Unauthorized. Check your access token, workspace id and tower server url.");
                    break;

                case 403:
                    String forbiddenMessage = decodeMessage(ex);
                    print(err, forbiddenMessage == null ? "Forbidden" : forbiddenMessage);
                    break;

                default:
                    print(err, decodeMessage(ex));
            }
            return;
        }

        if (e instanceof ProcessingException) {
            // The response arrived but could not be read: show why, it is not a connection problem.
            // A response cut off mid-body (JsonEOFException) still is one, so it keeps the hint below.
            if (e.getCause() instanceof JsonProcessingException && !(e.getCause() instanceof JsonEOFException)) {
                print(err, "Cannot read the server response: " + e.getCause().getMessage());
                return;
            }
            print(err, e.getMessage());
            print(err, "Connection error. Check the connection using the command 'tw info'.");
            return;
        }

        e.printStackTrace(err);
    }

    private static void print(PrintWriter err, String line) {
        err.println(CommandLine.Help.Ansi.AUTO.string((String.format("%n @|bold,red ERROR:|@ @|red %s|@%n", line))));
    }

    public static String decodeMessage(ApiException ex) {
        if (ex.getResponseBody() == null) {
            return ex.getMessage();
        }

        try {
            ApiExceptionMessage message = parseJson(ex.getResponseBody(), ApiExceptionMessage.class);
            return message.getMessage();
        } catch (JsonProcessingException e) {
            // On exception return as it is
        }

        return ex.getResponseBody();

    }

    public static <S extends Enum<?>> Integer waitStatus(PrintWriter out, boolean showProgress, S targetStatus, S[] allStates, Callable<S> checkStatus, S... endStates ) throws InterruptedException {
        return waitStatus(out, showProgress, null, targetStatus, allStates, checkStatus, endStates);
    }

    /**
     * Polls {@code checkStatus} until it reports {@code targetStatus} or a later/end state. A failed poll or a status
     * outside {@code allStates} keeps polling: the resource already exists, so reporting it as failed would make
     * callers retry and duplicate it. Polling gives up with {@link StatusCheckFailedException} on an authorization or
     * not-found error, or once polls have kept failing for {@link #MAX_FAILING_POLLS}.
     */
    public static <S extends Enum<?>> Integer waitStatus(PrintWriter out, boolean showProgress, Supplier<String> additionalProgressSteps, S targetStatus, S[] allStates, Callable<S> checkStatus, S... endStates ) throws InterruptedException {

        Map<S, Integer> positions = new HashMap<>();
        for (int i=0; i < allStates.length; i++) {
            positions.put(allStates[i], i);
        }

        Set<S> immutableStates = new HashSet<S>(Arrays.asList(endStates));

        int secondsToSleep = 2;
        int maxSecondsToSleep = 120;
        int targetPos = positions.get(targetStatus);
        int currentPos = -1;
        S status = null;
        S lastReported = null;
        Instant failingSince = null;

        if (showProgress) {
            out.print(String.format("  Waiting %s status...", targetStatus));
            out.flush();
        }

        do {
            TimeUnit.SECONDS.sleep(secondsToSleep);
            if (secondsToSleep < maxSecondsToSleep) {
                secondsToSleep += 1;
            }

            try {
                status = checkStatus.call();
                failingSince = null;
            } catch (InterruptedException e) {
                throw e;
            } catch (Exception e) {
                failingSince = failingSince == null ? Instant.now() : failingSince;
                if (isPermanentFailure(e) || Duration.between(failingSince, Instant.now()).compareTo(MAX_FAILING_POLLS) > 0) {
                    if (showProgress) {
                        out.print("  [UNKNOWN]\n\n");
                        out.flush();
                    }
                    throw new StatusCheckFailedException(describeFailure(e), e);
                }
                if (showProgress) {
                    out.print('.');
                    out.flush();
                }
                continue;
            }

            currentPos = positions.getOrDefault(status, currentPos);
            if (showProgress) {
                out.print('.');
                if (lastReported != status) {
                    if(additionalProgressSteps != null) {
                        out.print("\n  Status transitioned to: ");
                    }
                    out.print(String.format("%s", status));
                    lastReported = status;
                }
                if (additionalProgressSteps != null) {
                    out.print(additionalProgressSteps.get());
                }
                out.flush();
            }
        } while (currentPos < targetPos && !immutableStates.contains(status));

        if (showProgress) {
            if (additionalProgressSteps != null) {
                out.print(additionalProgressSteps.get());
            }
            out.print(currentPos == targetPos ? "  [DONE]\n\n" : "  [ERROR]\n\n");
            out.flush();
        }

        return currentPos == targetPos ? CommandLine.ExitCode.OK : CommandLine.ExitCode.SOFTWARE;
    }

    private static boolean isPermanentFailure(Exception e) {
        return e instanceof ApiException api && (api.getCode() == 401 || api.getCode() == 403 || api.getCode() == 404);
    }

    private static String describeFailure(Exception e) {
        if (e instanceof ApiException api && api.getCode() > 0) {
            return "HTTP " + api.getCode();
        }
        Throwable root = e;
        while (root.getCause() != null) {
            root = root.getCause();
        }
        return root.getMessage() != null ? root.getMessage() : root.getClass().getSimpleName();
    }

}
