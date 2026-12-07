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

package io.seqera.tower.cli.studios;

import io.seqera.tower.cli.BaseCmdTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockserver.client.MockServerClient;
import org.mockserver.model.MediaType;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockserver.model.HttpRequest.request;
import static org.mockserver.model.HttpResponse.response;

/**
 * A Studio stopped for a reason the CLI does not know (or that older SDKs did not know, like
 * USER_REQUESTED) must not break the Studios commands, neither for that Studio nor for the others
 * in the workspace.
 */
class StudiosStopReasonTest extends BaseCmdTest {

    private static final String WSP = "75887156211589";

    @BeforeEach
    void init(MockServerClient mock) {
        mock.reset();
        mock.when(request().withMethod("GET").withPath("/user-info"))
                .respond(response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON));
        mock.when(request().withMethod("GET").withPath("/user/1264/workspaces"))
                .respond(response().withStatusCode(200).withBody(loadResource("workspaces/workspaces_list")).withContentType(MediaType.APPLICATION_JSON));
    }

    // Adds 'stopReason' to every statusInfo of the fixture
    private String withStopReason(String fixture, String reason) {
        String original = new String(loadResource(fixture), StandardCharsets.UTF_8);
        String patched = original.replace("\"statusInfo\": {", "\"statusInfo\": {\"stopReason\": \"" + reason + "\",");
        // Fails if the fixture was reformatted, instead of silently testing nothing
        assertNotEquals(original, patched, "no statusInfo found in " + fixture);
        return patched;
    }

    private void mockList(MockServerClient mock, String reason) {
        mock.when(request().withMethod("GET").withPath("/studios").withQueryStringParameter("workspaceId", WSP))
                .respond(response().withStatusCode(200).withBody(withStopReason("studios/studios_list_response", reason)).withContentType(MediaType.APPLICATION_JSON));
    }

    private void mockView(MockServerClient mock, String reason) {
        mock.when(request().withMethod("GET").withPath("/studios/3e8370e7").withQueryStringParameter("workspaceId", WSP))
                .respond(response().withStatusCode(200).withBody(withStopReason("studios/studios_view_response_studio_stopped", reason)).withContentType(MediaType.APPLICATION_JSON));
    }

    private static void assertOk(ExecOut out) {
        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);
    }

    @ParameterizedTest
    @ValueSource(strings = {"USER_REQUESTED", "SOME_NEW_REASON"})
    void testList(String reason, MockServerClient mock) {
        mockList(mock, reason);
        ExecOut out = exec(mock, "studios", "list", "-w", WSP);
        assertOk(out);
        assertTrue(out.stdOut.contains("studio-7728"));
        assertTrue(out.stdOut.contains("studio-a66d"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"USER_REQUESTED", "SOME_NEW_REASON"})
    void testView(String reason, MockServerClient mock) {
        mockView(mock, reason);
        ExecOut out = exec(mock, "studios", "view", "-w", WSP, "-i", "3e8370e7");
        assertOk(out);
        assertTrue(out.stdOut.contains("studio-a66d"));
    }

    @Test
    void testUnreadableResponseShowsCause(MockServerClient mock) {
        // 'cpu' must be a number: the response cannot be read, but the connection is fine
        mock.when(request().withMethod("GET").withPath("/studios/3e8370e7").withQueryStringParameter("workspaceId", WSP))
                .respond(response().withStatusCode(200).withBody("{\"sessionId\": \"3e8370e7\", \"configuration\": {\"cpu\": \"lots\"}}").withContentType(MediaType.APPLICATION_JSON));

        ExecOut out = exec(mock, "studios", "view", "-w", WSP, "-i", "3e8370e7");
        assertTrue(out.stdErr.contains("Cannot read the server response"), out.stdErr);
        assertTrue(out.stdErr.contains("lots"), out.stdErr);
        assertFalse(out.stdErr.contains("Connection error"), out.stdErr);
    }

    @Test
    void testTruncatedResponseKeepsConnectionHint(MockServerClient mock) {
        // The body stops mid-object, as when the connection drops
        mock.when(request().withMethod("GET").withPath("/studios/3e8370e7").withQueryStringParameter("workspaceId", WSP))
                .respond(response().withStatusCode(200).withBody("{\"sessionId\": \"3e8370e7\", \"name\":").withContentType(MediaType.APPLICATION_JSON));

        ExecOut out = exec(mock, "studios", "view", "-w", WSP, "-i", "3e8370e7");
        assertTrue(out.stdErr.contains("Connection error"), out.stdErr);
        assertFalse(out.stdErr.contains("Cannot read the server response"), out.stdErr);
    }

    @ParameterizedTest
    @ValueSource(strings = {"USER_REQUESTED", "SOME_NEW_REASON"})
    void testStartByName(String reason, MockServerClient mock) {
        mockList(mock, reason);
        mockView(mock, reason);
        mock.when(request().withMethod("PUT").withPath("/studios/3e8370e7/start").withQueryStringParameter("workspaceId", WSP))
                .respond(response().withStatusCode(200).withBody(loadResource("studios/studios_start_response")).withContentType(MediaType.APPLICATION_JSON));

        assertOk(exec(mock, "studios", "start", "-w", WSP, "-n", "studio-a66d"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"USER_REQUESTED", "SOME_NEW_REASON"})
    void testStopByName(String reason, MockServerClient mock) {
        mockList(mock, reason);
        mock.when(request().withMethod("PUT").withPath("/studios/3e8370e7/stop").withQueryStringParameter("workspaceId", WSP))
                .respond(response().withStatusCode(200).withBody("{\"jobSubmitted\": true, \"sessionId\": \"3e8370e7\"}").withContentType(MediaType.APPLICATION_JSON));

        assertOk(exec(mock, "studios", "stop", "-w", WSP, "-n", "studio-a66d"));
    }
}
