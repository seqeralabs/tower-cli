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

package io.seqera.tower.cli.actions;

import com.fasterxml.jackson.core.JsonProcessingException;
import io.seqera.tower.cli.BaseCmdTest;
import io.seqera.tower.cli.commands.enums.OutputType;
import io.seqera.tower.cli.exceptions.ActionNotFoundException;
import io.seqera.tower.cli.exceptions.TowerException;
import io.seqera.tower.cli.responses.actions.ActionAdd;
import io.seqera.tower.cli.responses.actions.ActionUpdate;
import io.seqera.tower.cli.responses.actions.ActionsDelete;
import io.seqera.tower.cli.responses.actions.ActionsList;
import io.seqera.tower.cli.responses.actions.ActionsView;
import io.seqera.tower.model.ActionResponseDto;
import io.seqera.tower.model.ListActionsResponseActionInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockserver.client.MockServerClient;
import org.mockserver.matchers.MatchType;
import org.mockserver.model.MediaType;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

import static io.seqera.tower.cli.commands.AbstractApiCmd.USER_WORKSPACE_NAME;
import static io.seqera.tower.cli.utils.JsonHelper.parseJson;
import static org.apache.commons.lang3.StringUtils.chop;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockserver.matchers.Times.exactly;
import static org.mockserver.model.HttpRequest.request;
import static org.mockserver.model.HttpResponse.response;
import static org.mockserver.model.JsonBody.json;

class ActionsCmdTest extends BaseCmdTest {

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testList(OutputType format, MockServerClient mock) throws JsonProcessingException {
        mock.reset();

        mock.when(
                request().withMethod("GET").withPath("/actions"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("actions/actions_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/user-info"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(format, mock, "actions", "list");
        assertOutput(format, out, new ActionsList(Arrays.asList(parseJson(" {\n" +
                        "      \"id\": \"57byWxhmUDLLWIF4J97XEP\",\n" +
                        "      \"name\": \"hello\",\n" +
                        "      \"pipeline\": \"https://github.com/pditommaso/hello\",\n" +
                        "      \"source\": \"github\",\n" +
                        "      \"status\": \"ACTIVE\",\n" +
                        "      \"lastSeen\": \"2021-06-18T10:10:33Z\",\n" +
                        "      \"dateCreated\": \"2021-06-18T10:10:05Z\",\n" +
                        "      \"event\": {\n" +
                        "        \"@class\": \"io.seqera.tower.domain.github.GithubActionEvent\",\n" +
                        "        \"ref\": \"refs/heads/master\",\n" +
                        "        \"commitId\": \"af8d93083a36552914929a959f7576f62996032e\",\n" +
                        "        \"commitMessage\": \"Update README.md\",\n" +
                        "        \"pusherName\": \"pditommaso\",\n" +
                        "        \"pusherEmail\": \"paolo.ditommaso@gmail.com\",\n" +
                        "        \"timestamp\": \"2021-06-18T12:10:32+02:00\",\n" +
                        "        \"discriminator\": \"github\"\n" +
                        "      },\n" +
                        "      \"usageCmd\": null,\n" +
                        "      \"endpoint\": \"https://api.github.com/repos/pditommaso/hello/hooks/303166158\"\n" +
                        "    },", ListActionsResponseActionInfo.class),
                parseJson(" {\n" +
                        "      \"id\": \"58byWxhmUDLLWIF4J97XEP\",\n" +
                        "      \"name\": \"Bye\",\n" +
                        "      \"pipeline\": \"https://github.com/pditommaso/hello\",\n" +
                        "      \"source\": \"github\",\n" +
                        "      \"status\": \"ACTIVE\",\n" +
                        "      \"lastSeen\": \"2021-06-18T10:10:33Z\",\n" +
                        "      \"dateCreated\": \"2021-06-18T10:10:05Z\",\n" +
                        "      \"event\": {\n" +
                        "        \"@class\": \"io.seqera.tower.domain.github.GithubActionEvent\",\n" +
                        "        \"ref\": \"refs/heads/master\",\n" +
                        "        \"commitId\": \"af8d93083a36552914929a959f7576f62996032e\",\n" +
                        "        \"commitMessage\": \"Update README.md\",\n" +
                        "        \"pusherName\": \"pditommaso\",\n" +
                        "        \"pusherEmail\": \"paolo.ditommaso@gmail.com\",\n" +
                        "        \"timestamp\": \"2021-06-18T12:10:32+02:00\",\n" +
                        "        \"discriminator\": \"github\"\n" +
                        "      },\n" +
                        "      \"usageCmd\": null,\n" +
                        "      \"endpoint\": \"https://api.github.com/repos/pditommaso/hello/hooks/303166158\"\n" +
                        "    }", ListActionsResponseActionInfo.class)
        ), "jordi", baseUserUrl(mock, "jordi"), false));
    }

    @Test
    void testListEmpty(MockServerClient mock) {
        mock.reset();

        mock.when(
                request().withMethod("GET").withPath("/actions"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("{ \"actions\": [] }").withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/user-info"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(mock, "actions", "list");

        assertEquals(chop(new ActionsList(List.of(), "jordi", baseUserUrl(mock, "jordi"), false).toString()), out.stdOut);
        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testView(OutputType format, MockServerClient mock) throws JsonProcessingException {
        mock.reset();

        mock.when(
                request().withMethod("GET").withPath("/actions"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("actions/actions_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/actions/57byWxhmUDLLWIF4J97XEP"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("actions/action_view")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/user-info"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(format, mock, "actions", "view", "-n", "hello");
        assertOutput(format, out, new ActionsView(parseJson("{\n" +
                "    \"id\": \"57byWxhmUDLLWIF4J97XEP\",\n" +
                "    \"launch\": {\n" +
                "      \"id\": \"3htPtgK2KufwvQcovOko\",\n" +
                "      \"computeEnv\": {\n" +
                "        \"id\": \"1NcvsrdHeaKsrpgQ85NYpe\",\n" +
                "        \"name\": \"deleted-774901692352490\",\n" +
                "        \"description\": null,\n" +
                "        \"platform\": \"slurm-platform\",\n" +
                "        \"config\": {\n" +
                "          \"hostName\": \"slurm.seqera.io\",\n" +
                "          \"workDir\": \"/home/ubuntu/nf-work\",\n" +
                "          \"userName\": \"ubuntu\",\n" +
                "          \"preRunScript\": null,\n" +
                "          \"postRunScript\": null,\n" +
                "          \"headQueue\": \"long\",\n" +
                "          \"launchDir\": \"/home/ubuntu/nf-work\",\n" +
                "          \"headJobOptions\": null,\n" +
                "          \"computeQueue\": null,\n" +
                "          \"port\": null,\n" +
                "          \"maxQueueSize\": null,\n" +
                "          \"discriminator\": \"slurm-platform\"\n" +
                "        },\n" +
                "        \"dateCreated\": \"2021-06-18T08:58:21Z\",\n" +
                "        \"lastUpdated\": \"2021-06-18T08:58:21Z\",\n" +
                "        \"lastUsed\": \"2021-06-18T10:22:31Z\",\n" +
                "        \"deleted\": true,\n" +
                "        \"status\": \"AVAILABLE\",\n" +
                "        \"message\": null,\n" +
                "        \"primary\": null,\n" +
                "        \"credentialsId\": \"5KmzwVT34sT8ItofmP5S\"\n" +
                "      },\n" +
                "      \"pipeline\": \"https://github.com/pditommaso/hello\",\n" +
                "      \"workDir\": \"/home/ubuntu/nf-work\",\n" +
                "      \"revision\": null,\n" +
                "      \"configText\": null,\n" +
                "      \"paramsText\": null,\n" +
                "      \"preRunScript\": null,\n" +
                "      \"postRunScript\": null,\n" +
                "      \"mainScript\": null,\n" +
                "      \"entryName\": null,\n" +
                "      \"schemaName\": null,\n" +
                "      \"resume\": false,\n" +
                "      \"pullLatest\": false,\n" +
                "      \"stubRun\": false,\n" +
                "      \"sessionId\": null,\n" +
                "      \"configProfiles\": null,\n" +
                "      \"dateCreated\": \"2021-06-18T10:10:05Z\",\n" +
                "      \"lastUpdated\": \"2021-06-18T10:10:05Z\"\n" +
                "    },\n" +
                "    \"name\": \"hello\",\n" +
                "    \"hookId\": \"303166158\",\n" +
                "    \"hookUrl\": \"https://api.github.com/repos/pditommaso/hello/hooks/303166158\",\n" +
                "    \"message\": null,\n" +
                "    \"deleted\": null,\n" +
                "    \"source\": \"github\",\n" +
                "    \"status\": \"ACTIVE\",\n" +
                "    \"config\": {\n" +
                "      \"events\": [\n" +
                "        \"push\"\n" +
                "      ],\n" +
                "      \"discriminator\": \"github\"\n" +
                "    },\n" +
                "    \"event\": {\n" +
                "      \"ref\": \"refs/heads/master\",\n" +
                "      \"commitId\": \"af8d93083a36552914929a959f7576f62996032e\",\n" +
                "      \"commitMessage\": \"Update README.md\",\n" +
                "      \"pusherName\": \"pditommaso\",\n" +
                "      \"pusherEmail\": \"paolo.ditommaso@gmail.com\",\n" +
                "      \"timestamp\": \"2021-06-18T12:10:32+02:00\",\n" +
                "      \"discriminator\": \"github\"\n" +
                "    },\n" +
                "    \"lastSeen\": \"2021-06-18T10:10:33Z\",\n" +
                "    \"dateCreated\": \"2021-06-18T10:10:05Z\",\n" +
                "    \"lastUpdated\": \"2021-06-18T10:10:33Z\"\n" +
                "  }", ActionResponseDto.class), baseUserUrl(mock, USER_WORKSPACE_NAME)));
    }

    @Test
    void testViewNoActionFound(MockServerClient mock) {
        mock.reset();

        mock.when(
                request().withMethod("GET").withPath("/actions"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("actions/actions_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(mock, "actions", "view", "-n", "test");

        assertEquals("", out.stdOut);
        assertEquals(1, out.exitCode);
        assertEquals(errorMessage(out.app, new ActionNotFoundException("test", USER_WORKSPACE_NAME)), out.stdErr);
    }

    @Test
    void testViewNoWorkspaceActionsFound(MockServerClient mock) {
        mock.reset();

        mock.when(
                request().withMethod("GET").withPath("/actions"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("{ \"actions\": [] }").withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(mock, "actions", "view", "-n", "test");

        assertEquals("", out.stdOut);
        assertEquals(1, out.exitCode);
        assertEquals(errorMessage(out.app, new ActionNotFoundException("test", USER_WORKSPACE_NAME)), out.stdErr);
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testDelete(OutputType format, MockServerClient mock) {
        mock.reset();

        mock.when(
                request().withMethod("GET").withPath("/actions"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("actions/actions_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/actions/57byWxhmUDLLWIF4J97XEP"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("actions/action_view")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("DELETE").withPath("/actions/57byWxhmUDLLWIF4J97XEP"), exactly(1)
        ).respond(
                response().withStatusCode(204)
        );

        ExecOut out = exec(format, mock, "actions", "delete", "-n", "hello");
        assertOutput(format, out, new ActionsDelete("hello", USER_WORKSPACE_NAME));
    }

    @Test
    void testDeleteError(MockServerClient mock) {
        mock.reset();

        mock.when(
                request().withMethod("GET").withPath("/actions"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("actions/actions_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/actions/57byWxhmUDLLWIF4J97XEP"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("actions/action_view")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("DELETE").withPath("/actions/57byWxhmUDLLWIF4J97XEP"), exactly(1)
        ).respond(
                response().withStatusCode(500)
        );

        ExecOut out = exec(mock, "actions", "delete", "-n", "hello");

        assertEquals("", out.stdOut);
        assertEquals(1, out.exitCode);
        assertEquals(errorMessage(out.app, new TowerException(String.format("Unable to delete action '%s' for workspace '%s'", "hello", USER_WORKSPACE_NAME))), out.stdErr);
    }

    @Test
    void testDeleteNotFound(MockServerClient mock) {
        mock.reset();

        mock.when(
                request().withMethod("GET").withPath("/actions"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("actions/actions_list")).withContentType(MediaType.APPLICATION_JSON)
        );


        ExecOut out = exec(mock, "actions", "delete", "-n", "test");

        assertEquals("", out.stdOut);
        assertEquals(1, out.exitCode);
        assertEquals(errorMessage(out.app, new ActionNotFoundException("test", USER_WORKSPACE_NAME)), out.stdErr);
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testAdd(OutputType format, MockServerClient mock) {
        mock.reset();

        mock.when(
                request().withMethod("GET").withPath("/compute-envs").withQueryStringParameter("status", "AVAILABLE"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("{\"computeEnvs\":[{\"id\":\"vYOK4vn7spw7bHHWBDXZ2\",\"name\":\"demo\",\"platform\":\"aws-batch\",\"status\":\"AVAILABLE\",\"message\":null,\"lastUsed\":null,\"primary\":true,\"workspaceName\":null,\"visibility\":null}]}").withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/compute-envs/vYOK4vn7spw7bHHWBDXZ2"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("compute_env_demo")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("POST").withPath("/actions"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("/actions/action_add")).withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(format, mock, "actions", "add", "github", "-n", "new-action", "--pipeline", "https://github.com/pditommaso/nf-sleep");
        assertOutput(format, out, new ActionAdd("new-action", USER_WORKSPACE_NAME, "2Z1g6MCWpOLgHLA65cw1qt"));
    }

    @Test
    void testAddWithComputeEnvConfig(MockServerClient mock) {
        mock.reset();

        mock.when(
                request().withMethod("GET").withPath("/compute-envs").withQueryStringParameter("status", "AVAILABLE"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("{\"computeEnvs\":[{\"id\":\"vYOK4vn7spw7bHHWBDXZ2\",\"name\":\"demo\",\"platform\":\"aws-batch\",\"status\":\"AVAILABLE\",\"primary\":true}]}").withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/compute-envs/vYOK4vn7spw7bHHWBDXZ2"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("{\"computeEnv\":{\"id\":\"vYOK4vn7spw7bHHWBDXZ2\",\"name\":\"demo\",\"platform\":\"aws-batch\",\"status\":\"AVAILABLE\",\"config\":{\"workDir\":\"s3://nextflow-ci/jordeu\",\"nextflowConfig\":\"nextflow_config\",\"discriminator\":\"aws-batch\"}}}").withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("POST").withPath("/actions")
                        .withBody(json("{\"launch\":{\"computeEnvId\":\"vYOK4vn7spw7bHHWBDXZ2\",\"workDir\":\"s3://nextflow-ci/jordeu\",\"configText\":\"nextflow_config\"}}")), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("/actions/action_add")).withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(mock, "actions", "add", "github", "-n", "new-action", "--pipeline", "https://github.com/pditommaso/nf-sleep");

        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);
    }

    @Test
    void testAddOverridingComputeEnvConfig(MockServerClient mock) throws IOException {
        mock.reset();

        mock.when(
                request().withMethod("GET").withPath("/compute-envs").withQueryStringParameter("status", "AVAILABLE"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("{\"computeEnvs\":[{\"id\":\"vYOK4vn7spw7bHHWBDXZ2\",\"name\":\"demo\",\"platform\":\"aws-batch\",\"status\":\"AVAILABLE\",\"primary\":true}]}").withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/compute-envs/vYOK4vn7spw7bHHWBDXZ2"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("{\"computeEnv\":{\"id\":\"vYOK4vn7spw7bHHWBDXZ2\",\"name\":\"demo\",\"platform\":\"aws-batch\",\"status\":\"AVAILABLE\",\"config\":{\"workDir\":\"s3://nextflow-ci/jordeu\",\"nextflowConfig\":\"nextflow_config\",\"discriminator\":\"aws-batch\"}}}").withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("POST").withPath("/actions")
                        .withBody(json("{\"launch\":{\"configText\":\"extra_config\"}}")), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("/actions/action_add")).withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(mock, "actions", "add", "github", "-n", "new-action", "--pipeline", "https://github.com/pditommaso/nf-sleep",
                "--config", tempFile("extra_config", "nextflow", "config"));

        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);
    }

    @Test
    void testAddWithFusionVersionAndTowerConfig(MockServerClient mock) throws IOException {
        mock.reset();

        mock.when(
                request().withMethod("GET").withPath("/compute-envs").withQueryStringParameter("status", "AVAILABLE"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("{\"computeEnvs\":[{\"id\":\"vYOK4vn7spw7bHHWBDXZ2\",\"name\":\"demo\",\"platform\":\"aws-batch\",\"status\":\"AVAILABLE\",\"primary\":true}]}").withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/compute-envs/vYOK4vn7spw7bHHWBDXZ2"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("compute_env_demo")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("POST").withPath("/actions")
                        .withBody(json("{\"launch\":{\"fusionVersion\":\"2.6\",\"towerConfig\":\"reports: {}\"}}")), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("/actions/action_add")).withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(mock, "actions", "add", "github", "-n", "new-action", "--pipeline", "https://github.com/pditommaso/nf-sleep",
                "--fusion-version", "2.6", "--tower-config", tempFile("reports: {}", "tower", "yml"));

        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);
    }

    @Test
    void testAddWithSecrets(MockServerClient mock) {
        mock.reset();

        mock.when(
                request().withMethod("GET").withPath("/compute-envs").withQueryStringParameter("status", "AVAILABLE"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("{\"computeEnvs\":[{\"id\":\"vYOK4vn7spw7bHHWBDXZ2\",\"name\":\"demo\",\"platform\":\"aws-batch\",\"status\":\"AVAILABLE\",\"primary\":true}]}").withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/compute-envs/vYOK4vn7spw7bHHWBDXZ2"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("compute_env_demo")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("POST").withPath("/actions")
                        .withBody(json("{\"launch\":{\"workspaceSecrets\":[\"WSP_ONE\",\"WSP_TWO\"],\"userSecrets\":[\"USR_ONE\"]}}")), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("/actions/action_add")).withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(mock, "actions", "add", "github", "-n", "new-action", "--pipeline", "https://github.com/pditommaso/nf-sleep",
                "--workspace-secrets", "WSP_ONE,WSP_TWO", "--user-secrets", "USR_ONE");

        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testAddWithOverwrite(OutputType format, MockServerClient mock) {
        mock.reset();

        mock.when(
                request().withMethod("GET").withPath("/user-info"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/actions"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("actions/actions_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/compute-envs").withQueryStringParameter("status", "AVAILABLE"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("{\"computeEnvs\":[{\"id\":\"vYOK4vn7spw7bHHWBDXZ2\",\"name\":\"demo\",\"platform\":\"aws-batch\",\"status\":\"AVAILABLE\",\"message\":null,\"lastUsed\":null,\"primary\":true,\"workspaceName\":null,\"visibility\":null}]}").withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/compute-envs/vYOK4vn7spw7bHHWBDXZ2"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("compute_env_demo")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("POST").withPath("/actions"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("/actions/action_add")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("DELETE").withPath("/actions/57byWxhmUDLLWIF4J97XEP"), exactly(1)
        ).respond(
                response().withStatusCode(204)
        );

        ExecOut out = exec(format, mock, "actions", "add", "github", "--overwrite", "-n", "hello", "--pipeline", "https://github.com/pditommaso/nf-sleep");
        assertOutput(format, out, new ActionAdd("hello", USER_WORKSPACE_NAME, "2Z1g6MCWpOLgHLA65cw1qt"));
    }

    @Test
    void testAddWithError(MockServerClient mock) {
        mock.reset();

        mock.when(
                request().withMethod("GET").withPath("/compute-envs").withQueryStringParameter("status", "AVAILABLE"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("{\"computeEnvs\":[{\"id\":\"vYOK4vn7spw7bHHWBDXZ2\",\"name\":\"demo\",\"platform\":\"aws-batch\",\"status\":\"AVAILABLE\",\"message\":null,\"lastUsed\":null,\"primary\":true,\"workspaceName\":null,\"visibility\":null}]}").withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/compute-envs/vYOK4vn7spw7bHHWBDXZ2"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("compute_env_demo")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("POST").withPath("/actions"), exactly(1)
        ).respond(
                response().withStatusCode(500)
        );

        ExecOut out = exec(mock, "actions", "add", "github", "-n", "new-action", "--pipeline", "https://github.com/pditommaso/nf-sleep");

        assertEquals("", out.stdOut);
        assertEquals(1, out.exitCode);
        assertEquals(errorMessage(out.app, new TowerException(String.format("Unable to add action for workspace '%s'", USER_WORKSPACE_NAME))), out.stdErr);
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testUpdate(OutputType format, MockServerClient mock) {
        mock.reset();

        mock.when(
                request().withMethod("GET").withPath("/actions"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("actions/actions_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/actions/57byWxhmUDLLWIF4J97XEP"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("actions/action_view")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/compute-envs").withQueryStringParameter("status", "AVAILABLE"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("{\"computeEnvs\":[{\"id\":\"vYOK4vn7spw7bHHWBDXZ2\",\"name\":\"demo\",\"platform\":\"aws-batch\",\"status\":\"AVAILABLE\",\"message\":null,\"lastUsed\":null,\"primary\":null,\"workspaceName\":null,\"visibility\":null}]}").withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/compute-envs/vYOK4vn7spw7bHHWBDXZ2"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("compute_env_demo")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("PUT").withPath("/actions/57byWxhmUDLLWIF4J97XEP"), exactly(1)
        ).respond(
                response().withStatusCode(204)
        );

        ExecOut out = exec(format, mock, "actions", "update", "-n", "hello");
        assertOutput(format, out, new ActionUpdate("hello", USER_WORKSPACE_NAME, "57byWxhmUDLLWIF4J97XEP"));
    }

    @Test
    void testUpdateWithSecrets(MockServerClient mock) {
        mockUpdateLookups(mock, actionViewWithStoredSecrets());

        mock.when(
                request().withMethod("PUT").withPath("/actions/57byWxhmUDLLWIF4J97XEP")
                        .withBody(json("{\"launch\":{\"workspaceSecrets\":[\"WSP_NEW\"],\"userSecrets\":[\"USR_NEW\"]}}")), exactly(1)
        ).respond(
                response().withStatusCode(204)
        );

        ExecOut out = exec(mock, "actions", "update", "-n", "hello", "--workspace-secrets", "WSP_NEW", "--user-secrets", "USR_NEW");

        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);
    }

    @Test
    void testUpdateKeepsStoredSecrets(MockServerClient mock) {
        mockUpdateLookups(mock, actionViewWithStoredSecrets());

        mock.when(
                request().withMethod("PUT").withPath("/actions/57byWxhmUDLLWIF4J97XEP")
                        .withBody(json("{\"launch\":{\"workspaceSecrets\":[\"WSP_STORED\"],\"userSecrets\":[\"USR_STORED\"]}}")), exactly(1)
        ).respond(
                response().withStatusCode(204)
        );

        ExecOut out = exec(mock, "actions", "update", "-n", "hello", "--revision", "main");

        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);
    }

    private String actionViewWithStoredSecrets() {
        return new String(loadResource("actions/action_view"), StandardCharsets.UTF_8)
                .replace("\"launch\": {", "\"launch\": {\"workspaceSecrets\": [\"WSP_STORED\"], \"userSecrets\": [\"USR_STORED\"],");
    }

    private void mockUpdateLookups(MockServerClient mock, String actionView) {
        mock.reset();

        mock.when(
                request().withMethod("GET").withPath("/actions"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("actions/actions_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/actions/57byWxhmUDLLWIF4J97XEP"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(actionView).withContentType(MediaType.APPLICATION_JSON)
        );
    }

    @Test
    void testUpdateWithError(MockServerClient mock) {
        mock.reset();

        mock.when(
                request().withMethod("GET").withPath("/actions"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("actions/actions_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/actions/57byWxhmUDLLWIF4J97XEP"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("actions/action_view")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/compute-envs").withQueryStringParameter("status", "AVAILABLE"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("{\"computeEnvs\":[{\"id\":\"vYOK4vn7spw7bHHWBDXZ2\",\"name\":\"demo\",\"platform\":\"aws-batch\",\"status\":\"AVAILABLE\",\"message\":null,\"lastUsed\":null,\"primary\":null,\"workspaceName\":null,\"visibility\":null}]}").withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/compute-envs/vYOK4vn7spw7bHHWBDXZ2"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("compute_env_demo")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("PUT").withPath("/actions/57byWxhmUDLLWIF4J97XEP"), exactly(1)
        ).respond(
                response().withStatusCode(500)
        );

        ExecOut out = exec(mock, "actions", "update", "-n", "hello");

        assertEquals("", out.stdOut);
        assertEquals(1, out.exitCode);
        assertEquals(errorMessage(out.app, new TowerException(String.format("Unable to update action '%s' for workspace '%s'", "hello", USER_WORKSPACE_NAME))), out.stdErr);
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testUpdateName(OutputType format, MockServerClient mock) {
        mock.reset();

        mock.when(
                request().withMethod("GET").withPath("/actions"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("actions/actions_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/actions/57byWxhmUDLLWIF4J97XEP"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("actions/action_view")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/compute-envs").withQueryStringParameter("status", "AVAILABLE"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("{\"computeEnvs\":[{\"id\":\"vYOK4vn7spw7bHHWBDXZ2\",\"name\":\"demo\",\"platform\":\"aws-batch\",\"status\":\"AVAILABLE\",\"message\":null,\"lastUsed\":null,\"primary\":null,\"workspaceName\":null,\"visibility\":null}]}").withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/compute-envs/vYOK4vn7spw7bHHWBDXZ2"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("compute_env_demo")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("PUT").withPath("/actions/57byWxhmUDLLWIF4J97XEP")
                        .withBody(json("{ \"name\": \"hello_world\" }", MatchType.ONLY_MATCHING_FIELDS)),
                exactly(1)
        ).respond(
                response().withStatusCode(204)
        );

        mock.when(
                request().withMethod("GET").withPath("/actions/validate")
                        .withQueryStringParameter("name", "hello_world"),
                exactly(1)
        ).respond(
                response().withStatusCode(204)
        );

        ExecOut out = exec(format, mock, "actions", "update", "-n", "hello", "--new-name", "hello_world");
        assertOutput(format, out, new ActionUpdate("hello", USER_WORKSPACE_NAME, "57byWxhmUDLLWIF4J97XEP"));
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testUpdateInvalidName(OutputType format, MockServerClient mock) {
        mock.reset();

        mock.when(
                request().withMethod("GET").withPath("/actions"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("actions/actions_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/actions/57byWxhmUDLLWIF4J97XEP"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("actions/action_view")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/compute-envs").withQueryStringParameter("status", "AVAILABLE"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("{\"computeEnvs\":[{\"id\":\"vYOK4vn7spw7bHHWBDXZ2\",\"name\":\"demo\",\"platform\":\"aws-batch\",\"status\":\"AVAILABLE\",\"message\":null,\"lastUsed\":null,\"primary\":null,\"workspaceName\":null,\"visibility\":null}]}").withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/compute-envs/vYOK4vn7spw7bHHWBDXZ2"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("compute_env_demo")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("PUT").withPath("/actions/57byWxhmUDLLWIF4J97XEP"),
                exactly(1)
        ).respond(
                response().withStatusCode(204)
        );

        mock.when(
                request().withMethod("GET").withPath("/actions/validate")
                        .withQueryStringParameter("name", "#hello"),
                exactly(1)
        ).respond(
                response().withStatusCode(400)
        );

        ExecOut out = exec(format, mock, "actions", "update", "-n", "hello", "--new-name", "#hello");

        assertEquals("", out.stdOut);
        assertEquals(1, out.exitCode);
        assertEquals(errorMessage(out.app, new TowerException(String.format("Action name '%s' is not valid", "#hello"))), out.stdErr);
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testPause(OutputType format, MockServerClient mock) throws IOException {
        mock.reset();

        mock.when(
                request().withMethod("GET").withPath("/actions"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("actions/actions_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/actions/57byWxhmUDLLWIF4J97XEP"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("actions/action_view")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/compute-envs").withQueryStringParameter("status", "AVAILABLE"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("{\"computeEnvs\":[{\"id\":\"vYOK4vn7spw7bHHWBDXZ2\",\"name\":\"demo\",\"platform\":\"aws-batch\",\"status\":\"AVAILABLE\",\"message\":null,\"lastUsed\":null,\"primary\":null,\"workspaceName\":null,\"visibility\":null}]}").withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/compute-envs/vYOK4vn7spw7bHHWBDXZ2"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("compute_env_demo")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("PUT").withPath("/actions/57byWxhmUDLLWIF4J97XEP"), exactly(1)
        ).respond(
                response().withStatusCode(204)
        );

        mock.when(
                request().withMethod("POST").withPath("/actions/57byWxhmUDLLWIF4J97XEP/pause"), exactly(1)
        ).respond(
                response().withStatusCode(204)
        );

        ExecOut out = exec(format, mock, "actions", "update", "-n", "hello", "-s", "pause");
        assertOutput(format, out, new ActionUpdate("hello", USER_WORKSPACE_NAME, "57byWxhmUDLLWIF4J97XEP"));
    }

    @Test
    void testPauseAlreadyPausedItem(MockServerClient mock) throws IOException {
        mock.reset();

        mock.when(
                request().withMethod("GET").withPath("/actions"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("actions/actions_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/actions/57byWxhmUDLLWIF4J97XEP"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("actions/action_view")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/compute-envs").withQueryStringParameter("status", "AVAILABLE"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("{\"computeEnvs\":[{\"id\":\"vYOK4vn7spw7bHHWBDXZ2\",\"name\":\"demo\",\"platform\":\"aws-batch\",\"status\":\"AVAILABLE\",\"message\":null,\"lastUsed\":null,\"primary\":null,\"workspaceName\":null,\"visibility\":null}]}").withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/compute-envs/vYOK4vn7spw7bHHWBDXZ2"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("compute_env_demo")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("PUT").withPath("/actions/57byWxhmUDLLWIF4J97XEP"), exactly(1)
        ).respond(
                response().withStatusCode(204)
        );

        ExecOut out = exec(mock, "actions", "update", "-n", "hello", "-s", "active");

        assertEquals("", out.stdOut);
        assertEquals(1, out.exitCode);
        assertEquals(errorMessage(out.app, new TowerException(String.format("The action is already set to '%s'", "ACTIVE"))), out.stdErr);
    }


    @Test
    void testPauseError(MockServerClient mock) throws IOException {
        mock.reset();

        mock.when(
                request().withMethod("GET").withPath("/actions"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("actions/actions_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/actions/57byWxhmUDLLWIF4J97XEP"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("actions/action_view")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/compute-envs").withQueryStringParameter("status", "AVAILABLE"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("{\"computeEnvs\":[{\"id\":\"vYOK4vn7spw7bHHWBDXZ2\",\"name\":\"demo\",\"platform\":\"aws-batch\",\"status\":\"AVAILABLE\",\"message\":null,\"lastUsed\":null,\"primary\":null,\"workspaceName\":null,\"visibility\":null}]}").withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/compute-envs/vYOK4vn7spw7bHHWBDXZ2"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("compute_env_demo")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("PUT").withPath("/actions/57byWxhmUDLLWIF4J97XEP"), exactly(1)
        ).respond(
                response().withStatusCode(204)
        );

        mock.when(
                request().withMethod("POST").withPath("/actions/57byWxhmUDLLWIF4J97XEP/pause"), exactly(1)
        ).respond(
                response().withStatusCode(500)
        );

        ExecOut out = exec(mock, "actions", "update", "-n", "hello", "-s", "pause");

        assertEquals("", out.stdOut);
        assertEquals(1, out.exitCode);
        assertEquals(errorMessage(out.app, new TowerException(String.format("An error has occur while setting the action '%s' to '%s'", "hello", "PAUSE"))), out.stdErr);
    }

    @Test
    void testAddWithoutSubCommands(MockServerClient mock) {
        ExecOut out = exec(mock, "actions", "add");
        assertEquals(1, out.exitCode);
        assertTrue(out.stdErr.contains("Missing Required Subcommand"));
    }

//    @ParameterizedTest
//    @EnumSource(OutputType.class)
//    void testLabels(OutputType format, MockServerClient mock) throws IOException {
//        mock.reset();
//        mock.when(
//                request().withMethod("GET").withPath("/labels"),exactly(1)
//        ).respond(
//                response().withStatusCode(200)
//        );
//
//        ExecOut out = exec(mock,"actions", "labels","label1,label2,label3","-n","action");
//        assertOutput(format,out,new ManageLabels(LabelsSubcmdOptions.Operation.set.prettyName,"action","1",0l));
//    }
}
