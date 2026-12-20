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

package io.seqera.tower.cli.runs;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import io.seqera.tower.ApiException;
import io.seqera.tower.JSON;
import io.seqera.tower.cli.BaseCmdTest;
import io.seqera.tower.cli.commands.enums.OutputType;
import io.seqera.tower.cli.commands.runs.download.enums.RunDownloadFileType;
import io.seqera.tower.cli.exceptions.RunNotFoundException;
import io.seqera.tower.cli.exceptions.ShowUsageException;
import io.seqera.tower.cli.exceptions.TowerException;
import io.seqera.tower.cli.responses.runs.RunCanceled;
import io.seqera.tower.cli.responses.runs.RunDeleted;
import io.seqera.tower.cli.responses.runs.RunLog;
import io.seqera.tower.cli.responses.runs.RunStarred;
import io.seqera.tower.cli.responses.runs.RunsDeleted;
import io.seqera.tower.cli.responses.runs.RunDump;
import io.seqera.tower.cli.responses.runs.RunFileDownloaded;
import io.seqera.tower.cli.responses.runs.RunList;
import io.seqera.tower.cli.responses.runs.RunSubmited;
import io.seqera.tower.cli.responses.runs.RunView;
import io.seqera.tower.cli.shared.WorkflowMetadata;
import io.seqera.tower.cli.utils.JsonHelper;
import io.seqera.tower.cli.utils.PaginationInfo;
import io.seqera.tower.cli.utils.TarFileHelper;
import io.seqera.tower.model.DescribeLaunchResponse;
import io.seqera.tower.model.DescribeTaskResponse;
import io.seqera.tower.model.DescribeWorkflowLaunchResponse;
import io.seqera.tower.model.DescribeWorkflowResponse;
import io.seqera.tower.model.GetProgressResponse;
import io.seqera.tower.model.GetWorkflowMetricsResponse;
import io.seqera.tower.model.LaunchDbDto;
import io.seqera.tower.model.ListTasksResponse;
import io.seqera.tower.model.ListWorkflowsResponseListWorkflowsElement;
import io.seqera.tower.model.ServiceInfo;
import io.seqera.tower.model.ServiceInfoResponse;
import io.seqera.tower.model.Task;
import io.seqera.tower.model.WorkflowLoad;
import io.seqera.tower.model.WorkflowDescribeResponseDto;
import io.seqera.tower.model.WorkflowMetrics;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockserver.client.MockServerClient;
import org.mockserver.matchers.MatchType;
import org.mockserver.matchers.Times;
import org.mockserver.model.MediaType;
import org.mockserver.verify.VerificationTimes;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

import static io.seqera.tower.cli.commands.AbstractApiCmd.USER_WORKSPACE_NAME;
import static io.seqera.tower.cli.utils.JsonHelper.parseJson;
import static org.apache.commons.lang3.StringUtils.chop;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockserver.matchers.Times.exactly;
import static org.mockserver.model.HttpRequest.request;
import static org.mockserver.model.HttpResponse.response;
import static org.mockserver.model.JsonBody.json;
import static org.mockserver.model.StringBody.subString;

class RunsCmdTest extends BaseCmdTest {

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testDelete(OutputType format, MockServerClient mock) {
        mock.when(
                request().withMethod("DELETE").withPath("/workflow/5dAZoXrcmZXRO4"), exactly(1)
        ).respond(
                response().withStatusCode(204)
        );

        ExecOut out = exec(format, mock, "runs", "delete", "-i", "5dAZoXrcmZXRO4");
        assertOutput(format, out, new RunDeleted("5dAZoXrcmZXRO4", USER_WORKSPACE_NAME));
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testDeleteMany(OutputType format, MockServerClient mock) {
        mock.when(
                request().withMethod("POST").withPath("/workflow/delete")
                        .withQueryStringParameter("force", "true")
                        .withBody(json("{\"workflowIds\":[\"5dAZoXrcmZXRO4\",\"3xFx5yTHcIWQl\",\"1Gm7JBQAcU6pVO\"]}", MatchType.STRICT)), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("{\"failedWorkflowIds\":[]}").withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(format, mock, "runs", "delete", "-i", "5dAZoXrcmZXRO4,3xFx5yTHcIWQl", "-i", "1Gm7JBQAcU6pVO", "--force");
        assertOutput(format, out, new RunsDeleted(List.of("5dAZoXrcmZXRO4", "3xFx5yTHcIWQl", "1Gm7JBQAcU6pVO"), List.of(), USER_WORKSPACE_NAME));
    }

    @Test
    void testDeleteManyPartialFailure(MockServerClient mock) {
        mock.when(
                request().withMethod("POST").withPath("/workflow/delete"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("{\"failedWorkflowIds\":[\"3xFx5yTHcIWQl\"]}").withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(mock, "runs", "delete", "-i", "5dAZoXrcmZXRO4,3xFx5yTHcIWQl");

        assertEquals("", out.stdErr);
        assertEquals(chop(new RunsDeleted(List.of("5dAZoXrcmZXRO4"), List.of("3xFx5yTHcIWQl"), USER_WORKSPACE_NAME).toString()), out.stdOut);
        assertTrue(out.stdOut.contains("'3xFx5yTHcIWQl' could not be deleted"), out.stdOut);
        assertEquals(1, out.exitCode);
    }

    @Test
    void testDeleteForbidden(MockServerClient mock) {
        mock.when(
                request().withMethod("DELETE").withPath("/workflow/5dAZoXrcmZXRO4"), exactly(1)
        ).respond(
                response().withStatusCode(403).withBody("{\"message\":\"Forbidden\"}").withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(mock, "runs", "delete", "-i", "5dAZoXrcmZXRO4");

        assertEquals(errorMessage(out.app, new ApiException(403, "", null, "{\"message\":\"Forbidden\"}")), out.stdErr);
        assertEquals("", out.stdOut);
        assertEquals(1, out.exitCode);
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testCancel(OutputType format, MockServerClient mock) {
        mock.when(
                request().withMethod("POST").withPath("/workflow/5dAZoXrcmZXRO4/cancel"), exactly(1)
        ).respond(
                response().withStatusCode(204)
        );

        ExecOut out = exec(format, mock, "runs", "cancel", "-i", "5dAZoXrcmZXRO4");
        assertOutput(format, out, new RunCanceled("5dAZoXrcmZXRO4", USER_WORKSPACE_NAME));
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testStar(OutputType format, MockServerClient mock) {
        mock.when(
                request().withMethod("POST").withPath("/workflow/5dAZoXrcmZXRO4/star"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("{\"workflowId\":\"5dAZoXrcmZXRO4\"}").withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(format, mock, "runs", "star", "-i", "5dAZoXrcmZXRO4");
        assertOutput(format, out, new RunStarred("5dAZoXrcmZXRO4", USER_WORKSPACE_NAME, true));
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testUnstar(OutputType format, MockServerClient mock) {
        mock.when(
                request().withMethod("DELETE").withPath("/workflow/5dAZoXrcmZXRO4/star"), exactly(1)
        ).respond(
                response().withStatusCode(204)
        );

        ExecOut out = exec(format, mock, "runs", "unstar", "-i", "5dAZoXrcmZXRO4");
        assertOutput(format, out, new RunStarred("5dAZoXrcmZXRO4", USER_WORKSPACE_NAME, false));
    }

    @Test
    void testUnstarNotStarred(MockServerClient mock) {
        mock.when(
                request().withMethod("DELETE").withPath("/workflow/5dAZoXrcmZXRO4/star"), exactly(1)
        ).respond(
                response().withStatusCode(404).withBody("{\"message\":\"Workflow '5dAZoXrcmZXRO4' is not starred\"}").withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(mock, "runs", "unstar", "-i", "5dAZoXrcmZXRO4");

        assertEquals(errorMessage(out.app, new ApiException(404, "", null, "{\"message\":\"Workflow '5dAZoXrcmZXRO4' is not starred\"}")), out.stdErr);
        assertEquals(1, out.exitCode);
    }

    @Test
    void testStarSendsAuthorization(MockServerClient mock) {
        mock.when(
                request().withMethod("POST").withPath("/workflow/5dAZoXrcmZXRO4/star"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("{\"workflowId\":\"5dAZoXrcmZXRO4\"}").withContentType(MediaType.APPLICATION_JSON)
        );

        exec(mock, "runs", "star", "-i", "5dAZoXrcmZXRO4");

        mock.verify(request().withMethod("POST").withPath("/workflow/5dAZoXrcmZXRO4/star")
                .withHeader("Authorization", "Bearer " + token()), VerificationTimes.atLeast(1));
    }

    @Test
    void testUnstarSendsAuthorization(MockServerClient mock) {
        mock.when(
                request().withMethod("DELETE").withPath("/workflow/5dAZoXrcmZXRO4/star"), exactly(1)
        ).respond(
                response().withStatusCode(204)
        );

        exec(mock, "runs", "unstar", "-i", "5dAZoXrcmZXRO4");

        mock.verify(request().withMethod("DELETE").withPath("/workflow/5dAZoXrcmZXRO4/star")
                .withHeader("Authorization", "Bearer " + token()), VerificationTimes.atLeast(1));
    }

    @Test
    void testCancelForbidden(MockServerClient mock) {
        mock.when(
                request().withMethod("POST").withPath("/workflow/5dAZoXrcmZXRO4/cancel"), exactly(1)
        ).respond(
                response().withStatusCode(403).withBody("{\"message\":\"Forbidden\"}").withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(mock, "runs", "cancel", "-i", "5dAZoXrcmZXRO4");

        assertEquals(errorMessage(out.app, new ApiException(403, "", null, "{\"message\":\"Forbidden\"}")), out.stdErr);
        assertEquals("", out.stdOut);
        assertEquals(1, out.exitCode);
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testList(OutputType format, MockServerClient mock) throws JsonProcessingException {

        mock.when(
                request().withMethod("GET").withPath("/workflow"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("workflow_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/user-info"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(format, mock, "runs", "list");
        assertOutput(format, out, new RunList(USER_WORKSPACE_NAME, Arrays.asList(
                parseJson("""
                         {
                              "starred": false,
                              "workflow": {
                                "id": "5mDfiUtqyptDib",
                                "commandLine": "nextflow run https://github.com/grananda/nextflow-hello -name spontaneous_easley -with-tower https://scratch.staging-tower.xyz/api -r main",
                                "ownerId": 9,
                                "submit": "2021-09-22T05:45:44Z",
                                "dateCreated": "2021-09-22T05:45:44Z",
                                "lastUpdated": "2021-09-22T05:45:44Z",
                                "runName": "spontaneous_easley"
                              }
                            }\
                        """, ListWorkflowsResponseListWorkflowsElement.class),
                parseJson("""
                         {
                              "starred": false,
                              "workflow": {
                                "id": "6mDfiUtqyptDib",
                                "commandLine": "nextflow run https://github.com/grananda/nextflow-hello -name spontaneous_easley -with-tower https://scratch.staging-tower.xyz/api -r main",
                                "ownerId": 9,
                                "submit": "2021-09-22T05:45:44Z",
                                "dateCreated": "2021-09-22T05:45:44Z",
                                "lastUpdated": "2021-09-22T05:45:44Z",
                                "runName": "spontaneous_easley"
                              }
                            }\
                        """, ListWorkflowsResponseListWorkflowsElement.class)
        ), baseUserUrl(mock, USER_WORKSPACE_NAME), false, null));
    }

    @Test
    void testListWithOffset(MockServerClient mock) throws JsonProcessingException {

        mock.when(
                request().withMethod("GET").withPath("/workflow")
                        .withQueryStringParameter("offset", "1")
                        .withQueryStringParameter("max", "2"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("workflow_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/user-info"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(mock, "runs", "list", "--offset", "1", "--max", "2");

        assertEquals("", out.stdErr);
        assertEquals(chop(new RunList(USER_WORKSPACE_NAME, Arrays.asList(
                parseJson("""
                         {
                              "starred": false,
                              "workflow": {
                                "id": "5mDfiUtqyptDib",
                                "commandLine": "nextflow run https://github.com/grananda/nextflow-hello -name spontaneous_easley -with-tower https://scratch.staging-tower.xyz/api -r main",
                                "ownerId": 9,
                                "submit": "2021-09-22T05:45:44Z",
                                "dateCreated": "2021-09-22T05:45:44Z",
                                "lastUpdated": "2021-09-22T05:45:44Z",
                                "runName": "spontaneous_easley"
                              }
                            }\
                        """, ListWorkflowsResponseListWorkflowsElement.class),
                parseJson("""
                         {
                              "starred": false,
                              "workflow": {
                                "id": "6mDfiUtqyptDib",
                                "commandLine": "nextflow run https://github.com/grananda/nextflow-hello -name spontaneous_easley -with-tower https://scratch.staging-tower.xyz/api -r main",
                                "ownerId": 9,
                                "submit": "2021-09-22T05:45:44Z",
                                "dateCreated": "2021-09-22T05:45:44Z",
                                "lastUpdated": "2021-09-22T05:45:44Z",
                                "runName": "spontaneous_easley"
                              }
                            }\
                        """, ListWorkflowsResponseListWorkflowsElement.class)
        ), baseUserUrl(mock, USER_WORKSPACE_NAME), false, PaginationInfo.from(1, 2)).toString()), out.stdOut);
        assertEquals(0, out.exitCode);
    }

    @Test
    void testListWithPage(MockServerClient mock) throws JsonProcessingException {

        mock.when(
                request().withMethod("GET").withPath("/workflow")
                        .withQueryStringParameter("offset", "0")
                        .withQueryStringParameter("max", "2"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("workflow_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/user-info"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(mock, "runs", "list", "--page", "1", "--max", "2");

        assertEquals("", out.stdErr);
        assertEquals(chop(new RunList(USER_WORKSPACE_NAME, Arrays.asList(
                parseJson("""
                         {
                              "starred": false,
                              "workflow": {
                                "id": "5mDfiUtqyptDib",
                                "commandLine": "nextflow run https://github.com/grananda/nextflow-hello -name spontaneous_easley -with-tower https://scratch.staging-tower.xyz/api -r main",
                                "ownerId": 9,
                                "submit": "2021-09-22T05:45:44Z",
                                "dateCreated": "2021-09-22T05:45:44Z",
                                "lastUpdated": "2021-09-22T05:45:44Z",
                                "runName": "spontaneous_easley"
                              }
                            }\
                        """, ListWorkflowsResponseListWorkflowsElement.class),
                parseJson("""
                         {
                              "starred": false,
                              "workflow": {
                                "id": "6mDfiUtqyptDib",
                                "commandLine": "nextflow run https://github.com/grananda/nextflow-hello -name spontaneous_easley -with-tower https://scratch.staging-tower.xyz/api -r main",
                                "ownerId": 9,
                                "submit": "2021-09-22T05:45:44Z",
                                "dateCreated": "2021-09-22T05:45:44Z",
                                "lastUpdated": "2021-09-22T05:45:44Z",
                                "runName": "spontaneous_easley"
                              }
                            }\
                        """, ListWorkflowsResponseListWorkflowsElement.class)
        ), baseUserUrl(mock, USER_WORKSPACE_NAME), false, PaginationInfo.from(null, 2, 1, null)).toString()), out.stdOut);
        assertEquals(0, out.exitCode);
    }

    @Test
    void testListWithConflictingPageable(MockServerClient mock) {

        ExecOut out = exec(mock, "runs", "list", "--page", "1", "--offset", "0", "--max", "2");

        assertEquals(errorMessage(out.app, new TowerException("Please use either --page or --offset as pagination parameter")), out.stdErr);
        assertEquals("", out.stdOut);
        assertEquals(1, out.exitCode);
    }

    @Test
    void testListEmpty(MockServerClient mock) {

        mock.when(
                request().withMethod("GET").withPath("/workflow"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("{\"workflows\": []}").withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/user-info"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(mock, "runs", "list");

        assertEquals("", out.stdErr);
        assertEquals(chop(new RunList(USER_WORKSPACE_NAME, List.of(), baseUserUrl(mock, USER_WORKSPACE_NAME), false, null).toString()), out.stdOut);
        assertEquals(0, out.exitCode);
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testView(OutputType format, MockServerClient mock) throws JsonProcessingException {

        mock.when(
                request().withMethod("GET").withPath("/workflow/5mDfiUtqyptDib"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("workflow_view")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/workflow/5mDfiUtqyptDib/progress"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("workflow_progress")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/workflow/5mDfiUtqyptDib/launch"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("launch_view")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/compute-envs/3xkkzYH2nbD3nZjrzKm0oR"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("compute_env_view")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/user-info"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(format, mock, "runs", "view", "-i", "5mDfiUtqyptDib");

        WorkflowDescribeResponseDto workflow = parseJson("""
                {
                    "id": "5mDfiUtqyptDib",
                    "submit": "2021-09-22T05:45:44Z",
                    "start": null,
                    "complete": null,
                    "dateCreated": "2021-09-22T05:45:44Z",
                    "lastUpdated": "2021-09-22T05:45:44Z",
                    "runName": "spontaneous_easley",
                    "sessionId": "ecaad2dd-83bb-4e0d-9418-d84f177e1e74",
                    "profile": null,
                    "workDir": "s3://nextflow-ci/julio",
                    "commitId": null,
                    "userName": "jfernandez74",
                    "scriptId": null,
                    "revision": "main",
                    "commandLine": "nextflow run https://github.com/grananda/nextflow-hello -name spontaneous_easley -with-tower https://scratch.staging-tower.xyz/api -r main",
                    "projectName": "grananda/nextflow-hello",
                    "scriptName": null,
                    "launchId": "5SCyEXKrCqFoGzOXGpesr5",
                    "status": "SUBMITTED",
                    "configFiles": null,
                    "params": null,
                    "configText": null,
                    "manifest": null,
                    "nextflow": null,
                    "stats": null,
                    "errorMessage": null,
                    "errorReport": null,
                    "deleted": null,
                    "peakLoadCpus": null,
                    "peakLoadTasks": null,
                    "peakLoadMemory": null,
                    "projectDir": null,
                    "homeDir": null,
                    "container": null,
                    "repository": null,
                    "containerEngine": null,
                    "scriptFile": null,
                    "launchDir": null,
                    "duration": null,
                    "exitStatus": null,
                    "resume": false,
                    "success": null,
                    "logFile": null,
                    "outFile": null,
                    "operationId": null,
                    "ownerId": 9
                  }""", WorkflowDescribeResponseDto.class);

        WorkflowLoad workflowLoad = parseJson("""
                {
                      "cpus": 0,
                      "cpuTime": 0,
                      "cpuLoad": 0,
                      "memoryRss": 0,
                      "memoryReq": 0,
                      "readBytes": 0,
                      "writeBytes": 0,
                      "volCtxSwitch": 0,
                      "invCtxSwitch": 0,
                      "cost": null,
                      "loadTasks": 0,
                      "loadCpus": 0,
                      "loadMemory": 0,
                      "peakCpus": 0,
                      "peakTasks": 0,
                      "peakMemory": 0,
                      "executors": null,
                      "dateCreated": null,
                      "lastUpdated": null,
                      "cached": 0,
                      "pending": 0,
                      "submitted": 0,
                      "running": 0,
                      "succeeded": 0,
                      "failed": 0,
                      "memoryEfficiency": 0,
                      "cpuEfficiency": 0
                    }""", WorkflowLoad.class);

        Map<String, Object> general = new LinkedHashMap<>();
        general.put("id", workflow.getId());
        general.put("runName", workflow.getRunName());
        general.put("startingDate", workflow.getStart());
        general.put("commitId", workflow.getCommitId());
        general.put("sessionId", workflow.getSessionId());
        general.put("username", workflow.getUserName());
        general.put("workdir", workflow.getWorkDir());
        general.put("container", workflow.getContainer());
        general.put("executors", workflowLoad.getExecutors() != null ? String.join(", ", workflowLoad.getExecutors()) : null);
        general.put("computeEnv", "ce-aws-144996268157965");
        general.put("nextflowVersion", workflow.getNextflow() != null ? workflow.getNextflow().getVersion() : null);
        general.put("status", workflow.getStatus());
        general.put("labels", "");


        List<String> configFiles = new ArrayList<>();
        String configText = null;
        Map<String, Object> params = new HashMap<>();
        String command = null;
        Map<String, Object> status = new HashMap<>();
        List<Map<String, Object>> processes = new ArrayList<>();
        Map<String, Object> stats = new HashMap<>();
        Map<String, Object> load = new HashMap<>();
        Map<String, Object> utilization = new HashMap<>();

        assertOutput(format, out, new RunView(
                USER_WORKSPACE_NAME,
                general,
                configFiles,
                configText,
                params,
                command,
                status,
                processes,
                stats,
                load,
                utilization,
                baseUserUrl(mock, USER_WORKSPACE_NAME)
        ));
    }

    private void mockViewWithInstanceSplit(MockServerClient mock, String extraFields) {
        String body = new String(loadResource("workflow_view"), StandardCharsets.UTF_8)
                .replaceFirst("\\{\\s*\"workflow\":", "{" + extraFields + "\"workflow\":");

        mock.when(
                request().withMethod("GET").withPath("/workflow/5mDfiUtqyptDib"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(body).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/workflow/5mDfiUtqyptDib/progress"), Times.unlimited()
        ).respond(
                response().withStatusCode(200).withBody(loadResource("workflow_progress")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/workflow/5mDfiUtqyptDib/launch"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("launch_view")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/compute-envs/3xkkzYH2nbD3nZjrzKm0oR"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("compute_env_view")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/user-info"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON)
        );
    }

    @Test
    void testViewStatsWithInstanceSplit(MockServerClient mock) {
        mockViewWithInstanceSplit(mock, "\"provisioningModel\": \"spotFirst\", \"instancesProvisioned\": 10, "
                + "\"instancesSpot\": 7, \"instancesOnDemand\": 2, \"instancesUnknown\": 1,");

        ExecOut out = exec(mock, "runs", "view", "-i", "5mDfiUtqyptDib", "--stats");

        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);
        assertTrue(out.stdOut.contains("Provisioning Model") && out.stdOut.contains("spotFirst"), out.stdOut);
        assertTrue(out.stdOut.contains("Instances Provisioned") && out.stdOut.contains("10"), out.stdOut);
        assertTrue(out.stdOut.contains("Instances (Spot / On-Demand / Unknown)") && out.stdOut.contains("7 / 2 / 1"), out.stdOut);
    }

    @Test
    void testViewStatsWithInstanceSplitJson(MockServerClient mock) throws JsonProcessingException {
        mockViewWithInstanceSplit(mock, "\"provisioningModel\": \"spotFirst\", \"instancesProvisioned\": 10, "
                + "\"instancesSpot\": 7, \"instancesOnDemand\": 2, \"instancesUnknown\": 1,");

        ExecOut out = exec(OutputType.json, mock, "runs", "view", "-i", "5mDfiUtqyptDib", "--stats");

        assertEquals(0, out.exitCode);
        Map<String, Object> stats = (Map<String, Object>) JsonHelper.parseJson(out.stdOut, Map.class).get("stats");
        assertEquals("spotFirst", stats.get("provisioningModel"));
        assertEquals(10, stats.get("instancesProvisioned"));
        assertEquals(7, stats.get("instancesSpot"));
        assertEquals(2, stats.get("instancesOnDemand"));
        assertEquals(1, stats.get("instancesUnknown"));
    }

    @Test
    void testViewStatsWithoutInstanceSplit(MockServerClient mock) {
        mockViewWithInstanceSplit(mock, "");

        ExecOut out = exec(mock, "runs", "view", "-i", "5mDfiUtqyptDib", "--stats");

        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);
        assertTrue(out.stdOut.contains("Estimated Cost"), out.stdOut);
        assertTrue(!out.stdOut.contains("Provisioning Model") && !out.stdOut.contains("Instances"), out.stdOut);
    }

    @Test
    void testViewForbidden(MockServerClient mock) {
        mock.when(
                request().withMethod("GET").withPath("/workflow/5dAZoXrcmZXRO4"), exactly(1)
        ).respond(
                response().withStatusCode(403).withBody("{\"message\":\"Forbidden\"}").withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(mock, "runs", "view", "-i", "5dAZoXrcmZXRO4");

        assertEquals(errorMessage(out.app, new ApiException(403, "", null, "{\"message\":\"Forbidden\"}")), out.stdErr);
        assertEquals("", out.stdOut);
        assertEquals(1, out.exitCode);
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testRelaunch(OutputType format, MockServerClient mock) {
        mock.when(
                request().withMethod("POST").withPath("/workflow/launch"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("workflow_launch")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/workflow/5mDfiUtqyptDib"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("workflow_view")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/workflow/5mDfiUtqyptDib/launch"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("runs/workflow_launch")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/user-info"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON)
        );


        ExecOut out = exec(format, mock, "runs", "relaunch", "-i", "5mDfiUtqyptDib");
        assertOutput(format, out, new RunSubmited("35aLiS0bIM5efd", null, String.format("%s/user/jordi/watch/35aLiS0bIM5efd", url(mock)), "user"));
    }

    @Test
    void testRelaunchKeepsOriginalLaunchConfiguration(MockServerClient mock) {
        mock.reset();

        mock.when(
                request().withMethod("POST").withPath("/workflow/launch"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("workflow_launch")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/workflow/5mDfiUtqyptDib"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("workflow_view")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/workflow/5mDfiUtqyptDib/launch"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("runs/workflow_launch_v2")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/user-info"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(mock, "runs", "relaunch", "-i", "5mDfiUtqyptDib");

        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);
        mock.verify(request().withMethod("POST").withPath("/workflow/launch")
                .withBody(json("""
                    {
                        "launch":{
                            "id":"5SCyEXKrCqFoGzOXGpesr5",
                            "computeEnvId":"2lu3NFms1qRvwTVnrs1yhg",
                            "pipeline":"https://github.com/nf-core/rnaseq",
                            "pipelineSchemaId":42,
                            "resume":true,
                            "nextflowVersion":"26.04.6",
                            "fusionVersion":"2.5",
                            "towerConfig":"reports: {}",
                            "outputDir":"/outputs",
                            "syntaxParser":"v2"
                        }
                    }""")), VerificationTimes.exactly(1));
        // 'revision' carries the commit to run, so the original commitId must not be inherited
        mock.verify(request().withMethod("POST").withPath("/workflow/launch")
                .withBody(subString("\"commitId\"")), VerificationTimes.exactly(0));
    }

    @Test
    void testRelaunchOverridingSyntaxParser(MockServerClient mock) {
        mock.reset();

        mock.when(
                request().withMethod("POST").withPath("/workflow/launch"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("workflow_launch")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/workflow/5mDfiUtqyptDib"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("workflow_view")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/workflow/5mDfiUtqyptDib/launch"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("runs/workflow_launch_v2")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/user-info"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(mock, "runs", "relaunch", "-i", "5mDfiUtqyptDib", "--syntax-parser", "v1");

        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);
        mock.verify(request().withMethod("POST").withPath("/workflow/launch")
                .withBody(json("{\"launch\":{\"syntaxParser\":\"v1\"}}")), VerificationTimes.exactly(1));
    }

    @Test
    void testRelaunchWithCommitId(MockServerClient mock) {
        mock.reset();

        mock.when(request().withMethod("POST").withPath("/workflow/launch"), exactly(1))
                .respond(response().withStatusCode(200).withBody(loadResource("workflow_launch")).withContentType(MediaType.APPLICATION_JSON));
        mock.when(request().withMethod("GET").withPath("/workflow/5mDfiUtqyptDib"), exactly(1))
                .respond(response().withStatusCode(200).withBody(loadResource("workflow_view")).withContentType(MediaType.APPLICATION_JSON));
        mock.when(request().withMethod("GET").withPath("/workflow/5mDfiUtqyptDib/launch"), exactly(1))
                .respond(response().withStatusCode(200).withBody(loadResource("runs/workflow_launch_v2")).withContentType(MediaType.APPLICATION_JSON));
        mock.when(request().withMethod("GET").withPath("/user-info"), exactly(1))
                .respond(response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON));

        ExecOut out = exec(mock, "runs", "relaunch", "-i", "5mDfiUtqyptDib", "--commit-id", "abc123");

        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);
        mock.verify(request().withMethod("POST").withPath("/workflow/launch")
                .withBody(json("{\"launch\":{\"commitId\":\"abc123\"}}")), VerificationTimes.exactly(1));
    }

    @Test
    void testRelaunchOverridingFusionVersionAndTowerConfig(MockServerClient mock) throws IOException {
        mock.reset();

        mock.when(
                request().withMethod("POST").withPath("/workflow/launch"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("workflow_launch")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/workflow/5mDfiUtqyptDib"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("workflow_view")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/workflow/5mDfiUtqyptDib/launch"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("runs/workflow_launch_v2")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/user-info"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(mock, "runs", "relaunch", "-i", "5mDfiUtqyptDib", "--fusion-version", "2.6",
                "--tower-config", tempFile("reports: []", "tower", "yml"));

        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);
        mock.verify(request().withMethod("POST").withPath("/workflow/launch")
                .withBody(json("{\"launch\":{\"fusionVersion\":\"2.6\",\"towerConfig\":\"reports: []\"}}")), VerificationTimes.exactly(1));
    }

    @Test
    void testInvalidAuth(MockServerClient mock) {
        mock.when(
                request().withMethod("DELETE").withPath("/workflow/5dAZoXrcmZXRO4"), exactly(1)
        ).respond(
                response().withStatusCode(401)
        );

        ExecOut out = exec(mock, "runs", "delete", "-i", "5dAZoXrcmZXRO4");

        assertEquals(errorMessage(out.app, new ApiException(401, "Unauthorized")), out.stdErr);
        assertEquals("", out.stdOut);
        assertEquals(1, out.exitCode);
    }

    @Test
    void testShowUsage(MockServerClient mock) {

        ExecOut out = exec(mock, "runs");

        if (out.app != null) {
            assertEquals(errorMessage(out.app, new ShowUsageException(out.app.spec.subcommands().get("runs").getCommandSpec())), out.stdErr);
            assertEquals("", out.stdOut);
            assertEquals(1, out.exitCode);
        }
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testDownloadLog(OutputType format, MockServerClient mock) throws IOException {
        mock.when(
                request().withMethod("GET").withPath("/workflow/5dAZoXrcmZXRO4/download")
                        .withQueryStringParameter("fileName", "nf-5dAZoXrcmZXRO4.txt"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("runs/download", "txt")).withContentType(MediaType.APPLICATION_BINARY)
        );

        File file = new File(tempFile(new String(loadResource("runs/download", "txt")), "5dAZoXrcmZXRO", "txt"));

        ExecOut out = exec(format, mock, "runs", "view", "-i", "5dAZoXrcmZXRO4", "download");
        assertOutput(format, out, new RunFileDownloaded(file, RunDownloadFileType.stdout));
    }

    @Test
    void testDownloadTaskLog(MockServerClient mock) throws IOException {
        mock.when(
                request().withMethod("GET").withPath("/workflow/5dAZoXrcmZXRO4/download/5")
                        .withQueryStringParameter("fileName", ".command.out"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("runs/download-task", "txt")).withContentType(MediaType.APPLICATION_BINARY)
        );

        File file = new File(tempFile(new String(loadResource("runs/download-task", "txt")), "5dAZoXrcmZXRO", "txt"));

        ExecOut out = exec(mock, "runs", "view", "-i", "5dAZoXrcmZXRO4", "download", "-t", "5");
        assertEquals("", out.stdErr);
        assertEquals(new RunFileDownloaded(file, RunDownloadFileType.stdout).toString(), out.stdOut);
        assertEquals(0, out.exitCode);
    }

    @Test
    void testDownloadTaskFusionLogCompressed(MockServerClient mock) throws IOException {
        byte[] plainLog = "fusion log line 1\nfusion log line 2\n".getBytes(StandardCharsets.UTF_8);
        var gzipped = new ByteArrayOutputStream();
        try (var gz = new GZIPOutputStream(gzipped)) {
            gz.write(plainLog);
        }
        mock.when(
                request().withMethod("GET").withPath("/workflow/5dAZoXrcmZXRO4/download/5")
                        .withQueryStringParameter("fileName", ".fusion.log"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(gzipped.toByteArray()).withContentType(MediaType.parse("application/gzip"))
        );

        ExecOut out = exec(mock, "runs", "view", "-i", "5dAZoXrcmZXRO4", "download", "-t", "5", "--type", "fusion");
        assertEquals("", out.stdErr);
        assertEquals(new String(plainLog, StandardCharsets.UTF_8), out.stdOut);
        assertEquals(0, out.exitCode);
    }

    @Test
    void testDownloadTaskFusionLogPlain(MockServerClient mock) {
        mock.when(
                request().withMethod("GET").withPath("/workflow/5dAZoXrcmZXRO4/download/5")
                        .withQueryStringParameter("fileName", ".fusion.log"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("plain fusion log\n").withContentType(MediaType.TEXT_PLAIN)
        );

        ExecOut out = exec(mock, "runs", "view", "-i", "5dAZoXrcmZXRO4", "download", "-t", "5", "--type", "fusion");
        assertEquals("", out.stdErr);
        assertEquals("plain fusion log\n", out.stdOut);
        assertEquals(0, out.exitCode);
    }

    @ParameterizedTest
    @CsvSource({"tracer, .fusion/tracer.log", "snapshots, .fusion/snapshots.log"})
    void testDownloadTaskFusionSideLogs(String type, String fileName, MockServerClient mock) {
        mock.when(
                request().withMethod("GET").withPath("/workflow/5dAZoXrcmZXRO4/download/5")
                        .withQueryStringParameter("fileName", fileName), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(type + " log\n").withContentType(MediaType.TEXT_PLAIN)
        );

        ExecOut out = exec(mock, "runs", "view", "-i", "5dAZoXrcmZXRO4", "download", "-t", "5", "--type", type);
        assertEquals("", out.stdErr);
        assertEquals(type + " log\n", out.stdOut);
        assertEquals(0, out.exitCode);
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 404})
    void testDownloadTaskFusionLogNotAvailable(int status, MockServerClient mock) {
        mock.when(
                request().withMethod("GET").withPath("/workflow/5dAZoXrcmZXRO4/download/5")
                        .withQueryStringParameter("fileName", ".fusion/snapshots.log"), exactly(1)
        ).respond(
                response().withStatusCode(status)
        );

        ExecOut out = exec(mock, "runs", "view", "-i", "5dAZoXrcmZXRO4", "download", "-t", "5", "--type", "snapshots");
        assertEquals(errorMessage(out.app, new TowerException("The Fusion Snapshots log is not available for task 5")), out.stdErr);
        assertEquals("", out.stdOut);
        assertEquals(1, out.exitCode);
    }

    @Test
    void testDownloadTaskFusionLogUnknownTask(MockServerClient mock) {
        mock.when(
                request().withMethod("GET").withPath("/workflow/5dAZoXrcmZXRO4/download/999")
                        .withQueryStringParameter("fileName", ".fusion.log"), exactly(1)
        ).respond(
                response().withStatusCode(400).withBody("{\"message\":\"Unknown output for taskId: 999 and workflowId: 5dAZoXrcmZXRO4\"}").withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(mock, "runs", "view", "-i", "5dAZoXrcmZXRO4", "download", "-t", "999", "--type", "fusion");
        assertEquals(errorMessage(out.app, new TowerException("The Fusion log is not available for task 999 (Unknown output for taskId: 999 and workflowId: 5dAZoXrcmZXRO4)")), out.stdErr);
        assertEquals("", out.stdOut);
        assertEquals(1, out.exitCode);
    }

    @Test
    void testDownloadTaskFusionLogNotServed(MockServerClient mock) {
        // a Platform before seqeralabs/platform#14377 does not serve the tracer and snapshots logs
        mock.when(
                request().withMethod("GET").withPath("/workflow/5dAZoXrcmZXRO4/download/5")
                        .withQueryStringParameter("fileName", ".fusion/tracer.log"), exactly(1)
        ).respond(
                response().withStatusCode(400).withBody("{\"message\":\"Invalid task file output: .fusion/tracer.log\"}").withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(mock, "runs", "view", "-i", "5dAZoXrcmZXRO4", "download", "-t", "5", "--type", "tracer");
        assertEquals(errorMessage(out.app, new TowerException("The Fusion tracer log is not available for task 5: this Platform version does not serve .fusion/tracer.log yet")), out.stdErr);
        assertEquals("", out.stdOut);
        assertEquals(1, out.exitCode);
    }

    @Test
    void testDownloadTaskFusionLogMislabelledAsGzip(MockServerClient mock) {
        // the first bytes decide: a plain log served as application/gzip is returned as is
        mock.when(
                request().withMethod("GET").withPath("/workflow/5dAZoXrcmZXRO4/download/5")
                        .withQueryStringParameter("fileName", ".fusion.log"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("plain fusion log\n").withContentType(MediaType.parse("application/gzip"))
        );

        ExecOut out = exec(mock, "runs", "view", "-i", "5dAZoXrcmZXRO4", "download", "-t", "5", "--type", "fusion");
        assertEquals("", out.stdErr);
        assertEquals("plain fusion log\n", out.stdOut);
        assertEquals(0, out.exitCode);
    }

    @Test
    void testDownloadTaskFusionLogCorruptGzip(MockServerClient mock) throws IOException {
        var gzipped = new ByteArrayOutputStream();
        try (var gz = new GZIPOutputStream(gzipped)) {
            gz.write("compressed fusion log\n".repeat(1000).getBytes(StandardCharsets.UTF_8));
        }
        byte[] truncated = java.util.Arrays.copyOf(gzipped.toByteArray(), 30);
        mock.when(
                request().withMethod("GET").withPath("/workflow/5dAZoXrcmZXRO4/download/5")
                        .withQueryStringParameter("fileName", ".fusion.log"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(truncated).withContentType(MediaType.parse("application/gzip"))
        );

        ExecOut out = exec(mock, "runs", "view", "-i", "5dAZoXrcmZXRO4", "download", "-t", "5", "--type", "fusion");
        assertTrue(out.stdErr.contains("The file is gzip-compressed but could not be decompressed"), out.stdErr);
        assertEquals("", out.stdOut);
        assertEquals(1, out.exitCode);
    }

    @Test
    void testDownloadTaskFusionLogEmptyOnAzure(MockServerClient mock) {
        // Platform reads a missing Azure blob as an empty stream
        mock.when(
                request().withMethod("GET").withPath("/workflow/5dAZoXrcmZXRO4/download/5")
                        .withQueryStringParameter("fileName", ".fusion/tracer.log"), exactly(1)
        ).respond(
                response().withStatusCode(200).withContentType(MediaType.TEXT_PLAIN)
        );

        ExecOut out = exec(mock, "runs", "view", "-i", "5dAZoXrcmZXRO4", "download", "-t", "5", "--type", "tracer");
        assertEquals(errorMessage(out.app, new TowerException("The Fusion tracer log is not available for task 5")), out.stdErr);
        assertEquals("", out.stdOut);
        assertEquals(1, out.exitCode);
    }

    @Test
    void testDownloadTaskFusionLogGzipWithoutContentType(MockServerClient mock) throws IOException {
        var gzipped = new ByteArrayOutputStream();
        try (var gz = new GZIPOutputStream(gzipped)) {
            gz.write("compressed fusion log\n".getBytes(StandardCharsets.UTF_8));
        }
        mock.when(
                request().withMethod("GET").withPath("/workflow/5dAZoXrcmZXRO4/download/5")
                        .withQueryStringParameter("fileName", ".fusion.log"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(gzipped.toByteArray()).withContentType(MediaType.APPLICATION_BINARY)
        );

        ExecOut out = exec(mock, "runs", "view", "-i", "5dAZoXrcmZXRO4", "download", "-t", "5", "--type", "fusion");
        assertEquals("", out.stdErr);
        assertEquals("compressed fusion log\n", out.stdOut);
        assertEquals(0, out.exitCode);
    }

    @Test
    void testDownloadTaskFusionLogJson(MockServerClient mock) throws IOException {
        mock.when(
                request().withMethod("GET").withPath("/workflow/5dAZoXrcmZXRO4/download/5")
                        .withQueryStringParameter("fileName", ".fusion.log"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("plain fusion log\n").withContentType(MediaType.TEXT_PLAIN)
        );

        ExecOut out = exec(OutputType.json, mock, "runs", "view", "-i", "5dAZoXrcmZXRO4", "download", "-t", "5", "--type", "fusion");
        assertEquals("", out.stdErr);
        assertEquals("plain fusion log\n", JsonHelper.parseJson(out.stdOut, Map.class).get("fusion"));
        assertEquals(0, out.exitCode);
    }

    @Test
    void testDownloadFusionLogWithoutTask(MockServerClient mock) {
        ExecOut out = exec(mock, "runs", "view", "-i", "5dAZoXrcmZXRO4", "download", "--type", "tracer");
        assertEquals(errorMessage(out.app, new TowerException("The Fusion tracer log is only available for tasks: use -t <task_id>")), out.stdErr);
        assertEquals("", out.stdOut);
        assertEquals(1, out.exitCode);
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testLog(OutputType format, MockServerClient mock) {
        mock.when(
                request().withMethod("GET").withPath("/workflow/5dAZoXrcmZXRO4/log"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("""
                        {"log": {"entries": ["N E X T F L O W  ~  version 26.04.6", "Launching `main.nf`"], "pending": true, "truncated": false, "downloads": []}}""").withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(format, mock, "runs", "view", "-i", "5dAZoXrcmZXRO4", "log");
        assertOutput(format, out, new RunLog(List.of("N E X T F L O W  ~  version 26.04.6", "Launching `main.nf`"), false, null, null));
    }

    @Test
    void testLogPagesWithForwardToken(MockServerClient mock) {
        mock.when(
                request().withMethod("GET").withPath("/workflow/5dAZoXrcmZXRO4/log").withQueryStringParameter("next", "f/123"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("""
                        {"log": {"entries": ["second page"], "truncated": false, "forwardToken": "f/456"}}""").withContentType(MediaType.APPLICATION_JSON)
        );
        mock.when(
                request().withMethod("GET").withPath("/workflow/5dAZoXrcmZXRO4/log").withQueryStringParameter("next", "f/456"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("""
                        {"log": {"entries": [], "truncated": false, "forwardToken": "f/456"}}""").withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut page = exec(mock, "runs", "view", "-i", "5dAZoXrcmZXRO4", "log", "--next", "f/123");
        assertTrue(page.stdOut.startsWith("second page"), page.stdOut);
        assertTrue(page.stdOut.contains("--next f/456"), page.stdOut);

        // An empty page is the end of the available log: no cursor hint even though the stream returns one
        ExecOut end = exec(mock, "runs", "view", "-i", "5dAZoXrcmZXRO4", "log", "--next", "f/456");
        assertEquals(0, end.exitCode);
        assertTrue(!end.stdOut.contains("--next"), end.stdOut);
    }

    @Test
    void testTaskLogTruncatedWithMessage(MockServerClient mock) {
        mock.when(
                request().withMethod("GET").withPath("/workflow/5dAZoXrcmZXRO4/log/5"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("""
                        {"log": {"entries": ["Hello"], "pending": false, "truncated": true, "message": "Unable to retrieve output log - Cause: gone"}}""").withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(mock, "runs", "view", "-i", "5dAZoXrcmZXRO4", "log", "-t", "5");

        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);
        assertEquals(chop(new RunLog(List.of("Hello"), true, "Unable to retrieve output log - Cause: gone", null).toString()), out.stdOut);
        assertTrue(out.stdOut.startsWith("Hello"), out.stdOut);
        assertTrue(out.stdOut.contains("Log truncated"), out.stdOut);
    }

    @Test
    void testDumpRuns(MockServerClient mock) throws IOException {

        byte[] sampleServiceInfoBytes = loadResource("info/service-info");
        byte[] sampleDescribeWorkflowBytes = loadResource("workflow_view");
        byte[] sampleWorkflowProgressBytes = loadResource("workflow_progress");
        byte[] sampleWorkflowLog = loadResource("runs/download", "txt");
        byte[] sampleWorkflowMetricsBytes = loadResource("runs/runs_metrics");
        byte[] sampleTaskListBytes = loadResource("runs/tasks_list_response");
        byte[] sampleWorkflowLaunchBytes = loadResource("runs/workflow_launch");
        byte[] sampleLaunchBytes = loadResource("launch_view");

        ServiceInfoResponse sampleServiceInfo = fromJSON(sampleServiceInfoBytes, ServiceInfoResponse.class);
        DescribeWorkflowResponse sampleDescribeWorkflow = fromJSON(sampleDescribeWorkflowBytes, DescribeWorkflowResponse.class);
        GetProgressResponse sampleWorkflowProgress = fromJSON(sampleWorkflowProgressBytes, GetProgressResponse.class);
        GetWorkflowMetricsResponse sampleWorkflowMetrics = fromJSON(sampleWorkflowMetricsBytes, GetWorkflowMetricsResponse.class);
        ListTasksResponse sampleTaskList = fromJSON(sampleTaskListBytes, ListTasksResponse.class);
        DescribeWorkflowLaunchResponse sampleWorkflowLaunch = fromJSON(sampleWorkflowLaunchBytes, DescribeWorkflowLaunchResponse.class);
        DescribeLaunchResponse sampleLaunch = fromJSON(sampleLaunchBytes, DescribeLaunchResponse.class);

        String workflowRunId = "5mDfiUtqyptDib";
        mockDumpRequests(mock, workflowRunId);

        File file = new File(tempFile("", "test-dump-runs", ".tar.gz"));

        ExecOut out = exec(mock, "runs", "dump", "-i", workflowRunId, "-o", file.getAbsolutePath(), "--silent");
        assertEquals("", out.stdErr);
        assertEquals(new RunDump(workflowRunId, "user", file.toPath()).toString(), out.stdOut);
        assertEquals(0, out.exitCode);

        var serviceInfoJsonContent = TarFileHelper.readContentFile(file.toPath(), "service-info.json");
        var workflowJsonContent = TarFileHelper.readContentFile(file.toPath(), "workflow.json");
        var wfMetadataJsonContent = TarFileHelper.readContentFile(file.toPath(), "workflow-metadata.json");
        var wfLoadJsonContent = TarFileHelper.readContentFile(file.toPath(), "workflow-load.json");
        var wfLaunchJsonContent = TarFileHelper.readContentFile(file.toPath(), "workflow-launch.json");
        var wfMetricsJsonContent = TarFileHelper.readContentFile(file.toPath(), "workflow-metrics.json");
        var wfTasksJsonContent = TarFileHelper.readContentFile(file.toPath(), "workflow-tasks.json");
        var nxfLogJsonContent = TarFileHelper.readContentFile(file.toPath(), "nextflow.log");

        assertTrue(serviceInfoJsonContent.isPresent());
        assertTrue(workflowJsonContent.isPresent());
        assertTrue(wfMetadataJsonContent.isPresent());
        assertTrue(wfLoadJsonContent.isPresent());
        assertTrue(wfLaunchJsonContent.isPresent());
        assertTrue(wfMetricsJsonContent.isPresent());
        assertTrue(wfTasksJsonContent.isPresent());
        assertTrue(nxfLogJsonContent.isPresent());

        // service-info.json
        {
            ServiceInfo actual = fromJSON(serviceInfoJsonContent.get(), ServiceInfo.class);
            assertEquals(actual, sampleServiceInfo.getServiceInfo());
        }

        // workflow.json
        {
            WorkflowDescribeResponseDto actual = fromJSON(workflowJsonContent.get(), WorkflowDescribeResponseDto.class);
            // The dump omits explicit nulls, so compare JSON instead of JsonNullable-aware equals
            assertEquals(JsonHelper.prettyJson(sampleDescribeWorkflow.getWorkflow()), JsonHelper.prettyJson(actual));
        }

        // workflow-metadata.json
        {
            WorkflowMetadata actual = fromJSON(wfMetadataJsonContent.get(), WorkflowMetadata.class);

            assertEquals(sampleWorkflowLaunch.getLaunch().getPipelineId(), actual.getPipelineId());
            assertEquals(null, actual.getWorkspaceId());
            assertEquals(sampleDescribeWorkflow.getWorkflow().getOwnerId(), actual.getUserId());
            assertEquals(sampleDescribeWorkflow.getLabels(), actual.getLabels());
        }

        // workflow-load.json
        {
            WorkflowLoad actual = fromJSON(wfLoadJsonContent.get(), WorkflowLoad.class);
            assertEquals(JsonHelper.prettyJson(sampleWorkflowProgress.getProgress().getWorkflowProgress()), JsonHelper.prettyJson(actual));
        }

        // workflow-launch.json
        {
            LaunchDbDto actual = fromJSON(wfLaunchJsonContent.get(), LaunchDbDto.class);
            assertEquals(JsonHelper.prettyJson(sampleLaunch.getLaunch()), JsonHelper.prettyJson(actual));
        }

        // workflow-metrics.json
        {
            List<WorkflowMetrics> actual = new JSON()
                    .getContext(List.class)
                    .readValue(wfMetricsJsonContent.get(), new TypeReference<List<WorkflowMetrics>>(){});
            assertEquals(JsonHelper.prettyJson(sampleWorkflowMetrics.getMetrics()), JsonHelper.prettyJson(actual));
        }

        // workflow-tasks.json
        {
            List<Task> actual = new JSON()
                    .getContext(List.class)
                    .readValue(wfTasksJsonContent.get(), new TypeReference<List<Task>>(){});

            List<Task> expected = sampleTaskList.getTasks()
                    .stream()
                    .map(DescribeTaskResponse::getTask)
                    .toList();

            assertEquals(JsonHelper.prettyJson(expected), JsonHelper.prettyJson(actual));
        }

        // nextflow.log
        {
            String actual = new String(nxfLogJsonContent.get(), StandardCharsets.UTF_8);
            String expect = new String(sampleWorkflowLog, StandardCharsets.UTF_8);
            assertEquals(expect, actual);
        }

    }

    @Test
    void testDumpRunsFusionLogsNotServed(MockServerClient mock) throws IOException {

        String workflowRunId = "5mDfiUtqyptDib";
        mockDumpRequests(mock, workflowRunId);

        for (int task = 1; task <= 2; task++) {
            mock.when(
                    request().withMethod("GET").withPath("/workflow/" + workflowRunId + "/download/" + task)
                            .withQueryStringParameter("fileName", ".fusion.log"), exactly(1)
            ).respond(
                    response().withStatusCode(200).withBody("fusion log\n").withContentType(MediaType.TEXT_PLAIN)
            );
            for (String log : List.of(".fusion/tracer.log", ".fusion/snapshots.log")) {
                mock.when(
                        request().withMethod("GET").withPath("/workflow/" + workflowRunId + "/download/" + task)
                                .withQueryStringParameter("fileName", log), exactly(1)
                ).respond(
                        response().withStatusCode(400).withBody("{\"message\":\"Invalid task file output: " + log + "\"}").withContentType(MediaType.APPLICATION_JSON)
                );
            }
        }

        File file = new File(tempFile("", "test-dump-runs-not-served", ".tar.gz"));
        ExecOut out = exec(mock, "runs", "dump", "-i", workflowRunId, "-o", file.getAbsolutePath(), "--add-fusion-logs");
        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);
        // said once per file, not once per task
        assertEquals(1, out.stdOut.split(java.util.regex.Pattern.quote(".fusion/tracer.log skipped: this Platform version does not serve it yet"), -1).length - 1);
        assertEquals(1, out.stdOut.split(java.util.regex.Pattern.quote(".fusion/snapshots.log skipped: this Platform version does not serve it yet"), -1).length - 1);
        assertArrayEquals("fusion log\n".getBytes(StandardCharsets.UTF_8), TarFileHelper.readContentFile(file.toPath(), "tasks/1/.fusion.log").orElseThrow());
        assertTrue(TarFileHelper.readContentFile(file.toPath(), "tasks/1/.fusion/tracer.log").isEmpty());
    }

    @Test
    void testDumpRunsFusionLogs(MockServerClient mock) throws IOException {

        String workflowRunId = "5mDfiUtqyptDib";
        mockDumpRequests(mock, workflowRunId);

        // Task 1: Fusion compressed its log, Platform serves .fusion.log.gz as application/gzip
        byte[] plainLog = "fusion log line 1\nfusion log line 2\n".getBytes(StandardCharsets.UTF_8);
        var gzipped = new ByteArrayOutputStream();
        try (var gz = new GZIPOutputStream(gzipped)) {
            gz.write(plainLog);
        }
        mock.when(
                request().withMethod("GET").withPath("/workflow/" + workflowRunId + "/download/1")
                        .withQueryStringParameter("fileName", ".fusion.log"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(gzipped.toByteArray()).withContentType(MediaType.parse("application/gzip"))
        );

        // Task 2: plain log
        mock.when(
                request().withMethod("GET").withPath("/workflow/" + workflowRunId + "/download/2")
                        .withQueryStringParameter("fileName", ".fusion.log"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(plainLog).withContentType(MediaType.APPLICATION_BINARY)
        );

        // Task 1 also has the tracer and snapshots logs. Task 2 has neither: no tracer log on Azure (an empty 200,
        // skipped) and no snapshots log (404, skipped)
        mock.when(
                request().withMethod("GET").withPath("/workflow/" + workflowRunId + "/download/2")
                        .withQueryStringParameter("fileName", ".fusion/tracer.log"), exactly(1)
        ).respond(
                response().withStatusCode(200).withContentType(MediaType.TEXT_PLAIN)
        );
        mock.when(
                request().withMethod("GET").withPath("/workflow/" + workflowRunId + "/download/1")
                        .withQueryStringParameter("fileName", ".fusion/tracer.log"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("tracer log\n").withContentType(MediaType.TEXT_PLAIN)
        );
        mock.when(
                request().withMethod("GET").withPath("/workflow/" + workflowRunId + "/download/1")
                        .withQueryStringParameter("fileName", ".fusion/snapshots.log"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("snapshots log\n").withContentType(MediaType.TEXT_PLAIN)
        );

        File file = new File(tempFile("", "test-dump-runs-fusion", ".tar.gz"));

        ExecOut out = exec(mock, "runs", "dump", "-i", workflowRunId, "-o", file.getAbsolutePath(), "--add-fusion-logs", "--silent");
        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);

        // Compressed log is saved with its .gz extension and still gunzips to the original text
        assertTrue(TarFileHelper.readContentFile(file.toPath(), "tasks/1/.fusion.log").isEmpty());
        var compressed = TarFileHelper.readContentFile(file.toPath(), "tasks/1/.fusion.log.gz");
        assertTrue(compressed.isPresent());
        try (var gz = new GZIPInputStream(new ByteArrayInputStream(compressed.get()))) {
            assertArrayEquals(plainLog, gz.readAllBytes());
        }

        // Plain log keeps its name
        assertTrue(TarFileHelper.readContentFile(file.toPath(), "tasks/2/.fusion.log.gz").isEmpty());
        var plain = TarFileHelper.readContentFile(file.toPath(), "tasks/2/.fusion.log");
        assertTrue(plain.isPresent());
        assertArrayEquals(plainLog, plain.get());

        // Tracer and snapshots logs, where the task has them
        assertArrayEquals("tracer log\n".getBytes(StandardCharsets.UTF_8), TarFileHelper.readContentFile(file.toPath(), "tasks/1/.fusion/tracer.log").orElseThrow());
        assertArrayEquals("snapshots log\n".getBytes(StandardCharsets.UTF_8), TarFileHelper.readContentFile(file.toPath(), "tasks/1/.fusion/snapshots.log").orElseThrow());
        assertTrue(TarFileHelper.readContentFile(file.toPath(), "tasks/2/.fusion/tracer.log").isEmpty());
        assertTrue(TarFileHelper.readContentFile(file.toPath(), "tasks/2/.fusion/snapshots.log").isEmpty());
    }

    private void mockDumpRequests(MockServerClient mock, String workflowRunId) {
        mock.when(request().withMethod("GET").withPath("/user-info"), exactly(1))
                .respond(response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON));
        mock.when(request().withMethod("GET").withPath("/service-info"), exactly(1))
                .respond(response().withStatusCode(200).withBody(loadResource("info/service-info")).withContentType(MediaType.APPLICATION_JSON));
        mock.when(request().withMethod("GET").withPath("/workflow/" + workflowRunId).withQueryStringParameter("attributes", "labels,optimized"), exactly(1))
                .respond(response().withStatusCode(200).withBody(loadResource("workflow_view")).withContentType(MediaType.APPLICATION_JSON));
        mock.when(request().withMethod("GET").withPath("/workflow/" + workflowRunId + "/progress"), exactly(1))
                .respond(response().withStatusCode(200).withBody(loadResource("workflow_progress")).withContentType(MediaType.APPLICATION_JSON));
        mock.when(request().withMethod("GET").withPath("/workflow/" + workflowRunId + "/download").withQueryStringParameter("fileName", "nf-" + workflowRunId + ".log"), exactly(1))
                .respond(response().withStatusCode(200).withBody(loadResource("runs/download", "txt")).withContentType(MediaType.APPLICATION_BINARY));
        mock.when(request().withMethod("GET").withPath("/workflow/" + workflowRunId + "/metrics"), exactly(1))
                .respond(response().withStatusCode(200).withBody(loadResource("runs/runs_metrics")).withContentType(MediaType.APPLICATION_JSON));
        mock.when(request().withMethod("GET").withPath("/workflow/" + workflowRunId + "/tasks"), exactly(1))
                .respond(response().withStatusCode(200).withBody(loadResource("runs/tasks_list_response")).withContentType(MediaType.APPLICATION_JSON));
        mock.when(request().withMethod("GET").withPath("/workflow/" + workflowRunId + "/launch"), exactly(1))
                .respond(response().withStatusCode(200).withBody(loadResource("runs/workflow_launch")).withContentType(MediaType.APPLICATION_JSON));
        mock.when(request().withMethod("GET").withPath("/launch/5SCyEXKrCqFoGzOXGpesr5"), exactly(1))
                .respond(response().withStatusCode(200).withBody(loadResource("launch_view")).withContentType(MediaType.APPLICATION_JSON));
    }

    private static <T> T fromJSON(byte[] json, Class<T> clazz) throws JsonProcessingException {
        return JsonHelper.parseJson(new String(json, StandardCharsets.UTF_8), clazz);
    }

}