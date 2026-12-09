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

package io.seqera.tower.cli.participants;

import com.fasterxml.jackson.core.JsonProcessingException;
import io.seqera.tower.cli.BaseCmdTest;
import io.seqera.tower.cli.commands.enums.OutputType;
import io.seqera.tower.cli.commands.global.PaginationOptions;
import io.seqera.tower.cli.exceptions.TowerException;
import io.seqera.tower.cli.responses.participants.ParticipantAdded;
import io.seqera.tower.cli.responses.participants.ParticipantDeleted;
import io.seqera.tower.cli.responses.participants.ParticipantLeft;
import io.seqera.tower.cli.responses.participants.ParticipantUpdated;
import io.seqera.tower.cli.responses.participants.ParticipantsList;
import io.seqera.tower.cli.utils.PaginationInfo;
import io.seqera.tower.cli.utils.ResponseHelper;
import io.seqera.tower.model.AddParticipantResponse;
import io.seqera.tower.model.BudgetType;
import io.seqera.tower.model.ListMembersResponse;
import io.seqera.tower.model.ListParticipantsResponse;
import io.seqera.tower.model.MemberBudgetError;
import io.seqera.tower.model.MemberDbDto;
import io.seqera.tower.model.OrgRole;
import io.seqera.tower.model.ParticipantResponseDto;
import io.seqera.tower.model.ParticipantType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockserver.client.MockServerClient;
import org.mockserver.matchers.MatchType;
import org.mockserver.model.MediaType;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Arrays;
import java.util.List;

import static io.seqera.tower.cli.utils.JsonHelper.parseJson;
import static io.seqera.tower.cli.utils.JsonHelper.prettyJson;
import static org.apache.commons.lang3.StringUtils.chop;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockserver.matchers.Times.exactly;
import static org.mockserver.model.HttpRequest.request;
import static org.mockserver.model.HttpResponse.response;
import static org.mockserver.model.JsonBody.json;

class ParticipantsCmdTest extends BaseCmdTest {

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testList(OutputType format, MockServerClient mock) throws JsonProcessingException {
        mock.when(
                request().withMethod("GET").withPath("/user-info"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/user/1264/workspaces"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("workspaces/workspaces_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/orgs/27736513644467/workspaces/75887156211589/participants"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("participants/participants_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(format, mock, "participants", "list", "-w", "75887156211589");

        assertOutput(format, out, new ParticipantsList("organization1", "workspace1",
                Arrays.asList(
                        parseJson("{\n" +
                                "      \"participantId\": 48516118433516,\n" +
                                "      \"memberId\": 175703974560466,\n" +
                                "      \"userName\": \"jfernandez74\",\n" +
                                "      \"firstName\": null,\n" +
                                "      \"lastName\": null,\n" +
                                "      \"email\": \"jfernandez74@gmail.com\",\n" +
                                "      \"orgRole\": \"owner\",\n" +
                                "      \"teamId\": null,\n" +
                                "      \"teamName\": null,\n" +
                                "      \"wspRole\": \"owner\",\n" +
                                "      \"type\": \"MEMBER\",\n" +
                                "      \"teamAvatarUrl\": null,\n" +
                                "      \"userAvatarUrl\": \"https://www.gravatar.com/avatar/7d3c1ee212a3465233e161b451fb4d05?d=404\"\n" +
                                "    }", ParticipantResponseDto.class),
                        parseJson(" {\n" +
                                "      \"participantId\": 36791779798370,\n" +
                                "      \"memberId\": 255080245994226,\n" +
                                "      \"userName\": \"julio\",\n" +
                                "      \"firstName\": null,\n" +
                                "      \"lastName\": null,\n" +
                                "      \"email\": \"julio@seqera.io\",\n" +
                                "      \"orgRole\": \"member\",\n" +
                                "      \"teamId\": null,\n" +
                                "      \"teamName\": null,\n" +
                                "      \"wspRole\": \"admin\",\n" +
                                "      \"type\": \"MEMBER\",\n" +
                                "      \"teamAvatarUrl\": null,\n" +
                                "      \"userAvatarUrl\": \"https://www.gravatar.com/avatar/72918a9f674eaa696729917bec58760b?d=404\"\n" +
                                "    }", ParticipantResponseDto.class),
                        parseJson("{\n" +
                                "      \"participantId\": 110330443206779,\n" +
                                "      \"memberId\": 80726606082762,\n" +
                                "      \"userName\": \"julio2\",\n" +
                                "      \"firstName\": null,\n" +
                                "      \"lastName\": null,\n" +
                                "      \"email\": \"julio2@seqera.io\",\n" +
                                "      \"orgRole\": \"member\",\n" +
                                "      \"teamId\": null,\n" +
                                "      \"teamName\": null,\n" +
                                "      \"wspRole\": \"launch\",\n" +
                                "      \"type\": \"MEMBER\",\n" +
                                "      \"teamAvatarUrl\": null,\n" +
                                "      \"userAvatarUrl\": null\n" +
                                "    }", ParticipantResponseDto.class),
                        parseJson("{\n" +
                                "      \"participantId\": 110330443206780,\n" +
                                "      \"memberId\": 80726606082770,\n" +
                                "      \"userName\": \"jordi\",\n" +
                                "      \"firstName\": null,\n" +
                                "      \"lastName\": null,\n" +
                                "      \"email\": \"jordi@seqera.io\",\n" +
                                "      \"orgRole\": \"member\",\n" +
                                "      \"teamId\": null,\n" +
                                "      \"teamName\": null,\n" +
                                "      \"wspRole\": \"launch\",\n" +
                                "      \"type\": \"MEMBER\",\n" +
                                "      \"teamAvatarUrl\": null,\n" +
                                "      \"userAvatarUrl\": null\n" +
                                "    }", ParticipantResponseDto.class),
                        parseJson("{\n" +
                                "      \"participantId\": 179548688376545,\n" +
                                "      \"memberId\": null,\n" +
                                "      \"userName\": null,\n" +
                                "      \"firstName\": null,\n" +
                                "      \"lastName\": null,\n" +
                                "      \"email\": null,\n" +
                                "      \"orgRole\": null,\n" +
                                "      \"teamId\": 255717345477198,\n" +
                                "      \"teamName\": \"team-test-2\",\n" +
                                "      \"wspRole\": \"launch\",\n" +
                                "      \"type\": \"TEAM\",\n" +
                                "      \"teamAvatarUrl\": null,\n" +
                                "      \"userAvatarUrl\": null\n" +
                                "    }", ParticipantResponseDto.class)), PaginationInfo.from(new PaginationOptions(), 4L)));
    }

    @Test
    void testListWithOffset(MockServerClient mock) throws JsonProcessingException {
        mock.when(
                request().withMethod("GET").withPath("/user-info"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/user/1264/workspaces"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("workspaces/workspaces_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/orgs/27736513644467/workspaces/75887156211589/participants")
                        .withQueryStringParameter("offset", "1")
                        .withQueryStringParameter("max", "2"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("participants/participants_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(mock, "participants", "list", "-w", "75887156211589", "--offset", "1", "--max", "2");

        assertEquals("", out.stdErr);
        assertEquals(chop(new ParticipantsList("organization1", "workspace1",
                Arrays.asList(
                        parseJson("{\n" +
                                "      \"participantId\": 48516118433516,\n" +
                                "      \"memberId\": 175703974560466,\n" +
                                "      \"userName\": \"jfernandez74\",\n" +
                                "      \"firstName\": null,\n" +
                                "      \"lastName\": null,\n" +
                                "      \"email\": \"jfernandez74@gmail.com\",\n" +
                                "      \"orgRole\": \"owner\",\n" +
                                "      \"teamId\": null,\n" +
                                "      \"teamName\": null,\n" +
                                "      \"wspRole\": \"owner\",\n" +
                                "      \"type\": \"MEMBER\",\n" +
                                "      \"teamAvatarUrl\": null,\n" +
                                "      \"userAvatarUrl\": \"https://www.gravatar.com/avatar/7d3c1ee212a3465233e161b451fb4d05?d=404\"\n" +
                                "    }", ParticipantResponseDto.class),
                        parseJson(" {\n" +
                                "      \"participantId\": 36791779798370,\n" +
                                "      \"memberId\": 255080245994226,\n" +
                                "      \"userName\": \"julio\",\n" +
                                "      \"firstName\": null,\n" +
                                "      \"lastName\": null,\n" +
                                "      \"email\": \"julio@seqera.io\",\n" +
                                "      \"orgRole\": \"member\",\n" +
                                "      \"teamId\": null,\n" +
                                "      \"teamName\": null,\n" +
                                "      \"wspRole\": \"admin\",\n" +
                                "      \"type\": \"MEMBER\",\n" +
                                "      \"teamAvatarUrl\": null,\n" +
                                "      \"userAvatarUrl\": \"https://www.gravatar.com/avatar/72918a9f674eaa696729917bec58760b?d=404\"\n" +
                                "    }", ParticipantResponseDto.class),
                        parseJson("{\n" +
                                "      \"participantId\": 110330443206779,\n" +
                                "      \"memberId\": 80726606082762,\n" +
                                "      \"userName\": \"julio2\",\n" +
                                "      \"firstName\": null,\n" +
                                "      \"lastName\": null,\n" +
                                "      \"email\": \"julio2@seqera.io\",\n" +
                                "      \"orgRole\": \"member\",\n" +
                                "      \"teamId\": null,\n" +
                                "      \"teamName\": null,\n" +
                                "      \"wspRole\": \"launch\",\n" +
                                "      \"type\": \"MEMBER\",\n" +
                                "      \"teamAvatarUrl\": null,\n" +
                                "      \"userAvatarUrl\": null\n" +
                                "    }", ParticipantResponseDto.class),
                        parseJson("{\n" +
                                "      \"participantId\": 110330443206780,\n" +
                                "      \"memberId\": 80726606082770,\n" +
                                "      \"userName\": \"jordi\",\n" +
                                "      \"firstName\": null,\n" +
                                "      \"lastName\": null,\n" +
                                "      \"email\": \"jordi@seqera.io\",\n" +
                                "      \"orgRole\": \"member\",\n" +
                                "      \"teamId\": null,\n" +
                                "      \"teamName\": null,\n" +
                                "      \"wspRole\": \"launch\",\n" +
                                "      \"type\": \"MEMBER\",\n" +
                                "      \"teamAvatarUrl\": null,\n" +
                                "      \"userAvatarUrl\": null\n" +
                                "    }", ParticipantResponseDto.class),
                        parseJson("{\n" +
                                "      \"participantId\": 179548688376545,\n" +
                                "      \"memberId\": null,\n" +
                                "      \"userName\": null,\n" +
                                "      \"firstName\": null,\n" +
                                "      \"lastName\": null,\n" +
                                "      \"email\": null,\n" +
                                "      \"orgRole\": null,\n" +
                                "      \"teamId\": 255717345477198,\n" +
                                "      \"teamName\": \"team-test-2\",\n" +
                                "      \"wspRole\": \"launch\",\n" +
                                "      \"type\": \"TEAM\",\n" +
                                "      \"teamAvatarUrl\": null,\n" +
                                "      \"userAvatarUrl\": null\n" +
                                "    }", ParticipantResponseDto.class)), PaginationInfo.from(1, 2, null, 4L)).toString()), out.stdOut);
        assertEquals(0, out.exitCode);
    }

    @Test
    void testListWithPage(MockServerClient mock) throws JsonProcessingException {
        mock.when(
                request().withMethod("GET").withPath("/user-info"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/user/1264/workspaces"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("workspaces/workspaces_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/orgs/27736513644467/workspaces/75887156211589/participants")
                        .withQueryStringParameter("offset", "0")
                        .withQueryStringParameter("max", "2"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("participants/participants_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(mock, "participants", "list", "-w", "75887156211589", "--page", "1", "--max", "2");

        assertEquals("", out.stdErr);
        assertEquals(chop(new ParticipantsList("organization1", "workspace1",
                Arrays.asList(
                        parseJson("{\n" +
                                "      \"participantId\": 48516118433516,\n" +
                                "      \"memberId\": 175703974560466,\n" +
                                "      \"userName\": \"jfernandez74\",\n" +
                                "      \"firstName\": null,\n" +
                                "      \"lastName\": null,\n" +
                                "      \"email\": \"jfernandez74@gmail.com\",\n" +
                                "      \"orgRole\": \"owner\",\n" +
                                "      \"teamId\": null,\n" +
                                "      \"teamName\": null,\n" +
                                "      \"wspRole\": \"owner\",\n" +
                                "      \"type\": \"MEMBER\",\n" +
                                "      \"teamAvatarUrl\": null,\n" +
                                "      \"userAvatarUrl\": \"https://www.gravatar.com/avatar/7d3c1ee212a3465233e161b451fb4d05?d=404\"\n" +
                                "    }", ParticipantResponseDto.class),
                        parseJson(" {\n" +
                                "      \"participantId\": 36791779798370,\n" +
                                "      \"memberId\": 255080245994226,\n" +
                                "      \"userName\": \"julio\",\n" +
                                "      \"firstName\": null,\n" +
                                "      \"lastName\": null,\n" +
                                "      \"email\": \"julio@seqera.io\",\n" +
                                "      \"orgRole\": \"member\",\n" +
                                "      \"teamId\": null,\n" +
                                "      \"teamName\": null,\n" +
                                "      \"wspRole\": \"admin\",\n" +
                                "      \"type\": \"MEMBER\",\n" +
                                "      \"teamAvatarUrl\": null,\n" +
                                "      \"userAvatarUrl\": \"https://www.gravatar.com/avatar/72918a9f674eaa696729917bec58760b?d=404\"\n" +
                                "    }", ParticipantResponseDto.class),
                        parseJson("{\n" +
                                "      \"participantId\": 110330443206779,\n" +
                                "      \"memberId\": 80726606082762,\n" +
                                "      \"userName\": \"julio2\",\n" +
                                "      \"firstName\": null,\n" +
                                "      \"lastName\": null,\n" +
                                "      \"email\": \"julio2@seqera.io\",\n" +
                                "      \"orgRole\": \"member\",\n" +
                                "      \"teamId\": null,\n" +
                                "      \"teamName\": null,\n" +
                                "      \"wspRole\": \"launch\",\n" +
                                "      \"type\": \"MEMBER\",\n" +
                                "      \"teamAvatarUrl\": null,\n" +
                                "      \"userAvatarUrl\": null\n" +
                                "    }", ParticipantResponseDto.class),
                        parseJson("{\n" +
                                "      \"participantId\": 110330443206780,\n" +
                                "      \"memberId\": 80726606082770,\n" +
                                "      \"userName\": \"jordi\",\n" +
                                "      \"firstName\": null,\n" +
                                "      \"lastName\": null,\n" +
                                "      \"email\": \"jordi@seqera.io\",\n" +
                                "      \"orgRole\": \"member\",\n" +
                                "      \"teamId\": null,\n" +
                                "      \"teamName\": null,\n" +
                                "      \"wspRole\": \"launch\",\n" +
                                "      \"type\": \"MEMBER\",\n" +
                                "      \"teamAvatarUrl\": null,\n" +
                                "      \"userAvatarUrl\": null\n" +
                                "    }", ParticipantResponseDto.class),
                        parseJson("{\n" +
                                "      \"participantId\": 179548688376545,\n" +
                                "      \"memberId\": null,\n" +
                                "      \"userName\": null,\n" +
                                "      \"firstName\": null,\n" +
                                "      \"lastName\": null,\n" +
                                "      \"email\": null,\n" +
                                "      \"orgRole\": null,\n" +
                                "      \"teamId\": 255717345477198,\n" +
                                "      \"teamName\": \"team-test-2\",\n" +
                                "      \"wspRole\": \"launch\",\n" +
                                "      \"type\": \"TEAM\",\n" +
                                "      \"teamAvatarUrl\": null,\n" +
                                "      \"userAvatarUrl\": null\n" +
                                "    }", ParticipantResponseDto.class)), PaginationInfo.from(null, 2, 1, 4L)).toString()), out.stdOut);
        assertEquals(0, out.exitCode);
    }

    @Test
    void testListWithConflictingPageable(MockServerClient mock) throws JsonProcessingException {
        mock.when(
                request().withMethod("GET").withPath("/user-info"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/user/1264/workspaces"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("workspaces/workspaces_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/orgs/27736513644467/workspaces/75887156211589/participants")
                        .withQueryStringParameter("offset", "0")
                        .withQueryStringParameter("max", "2"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("participants/participants_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(mock, "participants", "list", "-w", "75887156211589", "--page", "1", "--offset", "0", "--max", "2");

        assertEquals(errorMessage(out.app, new TowerException("Please use either --page or --offset as pagination parameter")), out.stdErr);
        assertEquals("", out.stdOut);
        assertEquals(1, out.exitCode);
    }

    @Test
    void testListTeam(MockServerClient mock) throws JsonProcessingException {
        mock.when(
                request().withMethod("GET").withPath("/user-info"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/user/1264/workspaces"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("workspaces/workspaces_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/orgs/27736513644467/workspaces/75887156211589/participants"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("participants/participants_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(mock, "participants", "list", "-w", "75887156211589", "-t", "TEAM");

        assertEquals("", out.stdErr);
        assertEquals(chop(new ParticipantsList("organization1", "workspace1",
                List.of(
                        parseJson("{\n" +
                                "      \"participantId\": 179548688376545,\n" +
                                "      \"memberId\": null,\n" +
                                "      \"userName\": null,\n" +
                                "      \"firstName\": null,\n" +
                                "      \"lastName\": null,\n" +
                                "      \"email\": null,\n" +
                                "      \"orgRole\": null,\n" +
                                "      \"teamId\": 255717345477198,\n" +
                                "      \"teamName\": \"team-test-2\",\n" +
                                "      \"wspRole\": \"launch\",\n" +
                                "      \"type\": \"TEAM\",\n" +
                                "      \"teamAvatarUrl\": null,\n" +
                                "      \"userAvatarUrl\": null\n" +
                                "    }", ParticipantResponseDto.class)), null).toString()), out.stdOut);
        assertEquals(0, out.exitCode);
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testDeleteMemberParticipant(OutputType format, MockServerClient mock) {
        mock.when(
                request().withMethod("GET").withPath("/user-info"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/user/1264/workspaces"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("workspaces/workspaces_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/orgs/27736513644467/workspaces/75887156211589/participants").withQueryStringParameter("search", "julio"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("participants/participants_list_filter")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("DELETE").withPath("/orgs/27736513644467/workspaces/75887156211589/participants/36791779798370"), exactly(1)
        ).respond(
                response().withStatusCode(204)
        );

        ExecOut out = exec(format, mock, "participants", "delete", "-w", "75887156211589", "-n", "julio", "-t", "MEMBER");
        assertOutput(format, out, new ParticipantDeleted("julio", "workspace1"));
    }

    @Test
    void testDeleteTeam(MockServerClient mock) {
        mock.when(
                request().withMethod("GET").withPath("/user-info"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/user/1264/workspaces"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("workspaces/workspaces_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/orgs/27736513644467/workspaces/75887156211589/participants").withQueryStringParameter("search", "julio"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("participants/participants_list_filter")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("DELETE").withPath("/orgs/27736513644467/workspaces/75887156211589/participants/179548688376545"), exactly(1)
        ).respond(
                response().withStatusCode(204)
        );

        ExecOut out = exec(mock, "participants", "delete", "-w", "75887156211589", "-n", "julio", "-t", "TEAM");

        assertEquals("", out.stdErr);
        assertEquals(new ParticipantDeleted("julio", "workspace1").toString(), out.stdOut);
        assertEquals(0, out.exitCode);
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testLeave(OutputType format, MockServerClient mock) {
        mock.when(
                request().withMethod("GET").withPath("/user-info"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/user/1264/workspaces"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("workspaces/workspaces_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("DELETE").withPath("/orgs/27736513644467/workspaces/75887156211589/participants"), exactly(1)
        ).respond(
                response().withStatusCode(204)
        );

        ExecOut out = exec(format, mock, "participants", "leave", "-w", "75887156211589");
        assertOutput(format, out, new ParticipantLeft("workspace1"));
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testUpdateMemberParticipantRole(OutputType format, MockServerClient mock) {
        mock.when(
                request().withMethod("GET").withPath("/user-info"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/user/1264/workspaces"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("workspaces/workspaces_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/orgs/27736513644467/workspaces/75887156211589/participants").withQueryStringParameter("search", "julio"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("participants/participants_list_filter")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("PUT").withPath("/orgs/27736513644467/workspaces/75887156211589/participants/36791779798370/role"), exactly(1)
        ).respond(
                response().withStatusCode(204)
        );

        ExecOut out = exec(format, mock, "participants", "update", "-w", "75887156211589", "-n", "julio", "-r", "owner", "-t", "MEMBER");
        assertOutput(format, out, new ParticipantUpdated("workspace1", "julio", "owner"));
    }

    @Test
    void testUpdateTeamParticipantRole(MockServerClient mock) {
        mock.when(
                request().withMethod("GET").withPath("/user-info"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/user/1264/workspaces"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("workspaces/workspaces_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/orgs/27736513644467/workspaces/75887156211589/participants").withQueryStringParameter("search", "julio"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("participants/participants_list_filter")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("PUT").withPath("/orgs/27736513644467/workspaces/75887156211589/participants/179548688376545/role"), exactly(1)
        ).respond(
                response().withStatusCode(204)
        );

        ExecOut out = exec(mock, "participants", "update", "-w", "75887156211589", "-n", "julio", "-r", "my-role", "-t", "TEAM");

        assertEquals("", out.stdErr);
        assertEquals(new ParticipantUpdated("workspace1", "julio", "my-role").toString(), out.stdOut);
        assertEquals(0, out.exitCode);
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testAddMemberParticipantRole(OutputType format, MockServerClient mock) throws JsonProcessingException {
        mock.when(
                request().withMethod("GET").withPath("/user-info"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/user/1264/workspaces"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("workspaces/workspaces_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/orgs/27736513644467/members"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("members/members_list_filter")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("PUT").withPath("/orgs/27736513644467/workspaces/75887156211589/participants/add"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("participants/participant_add")).withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(format, mock, "participants", "add", "-w", "75887156211589", "-n", "julio", "-t", "MEMBER");

        assertOutput(format, out, new ParticipantAdded(parseJson("{\n" +
                "    \"participantId\": 110330443206779,\n" +
                "    \"memberId\": 80726606082762,\n" +
                "    \"userName\": \"julio\",\n" +
                "    \"firstName\": null,\n" +
                "    \"lastName\": null,\n" +
                "    \"email\": \"user@seqera.io\",\n" +
                "    \"orgRole\": \"member\",\n" +
                "    \"teamId\": null,\n" +
                "    \"teamName\": null,\n" +
                "    \"wspRole\": \"launch\",\n" +
                "    \"type\": \"MEMBER\",\n" +
                "    \"teamAvatarUrl\": null,\n" +
                "    \"userAvatarUrl\": null\n" +
                "  }", ParticipantResponseDto.class), "workspace1", List.of()));
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testAddParticipantWithOverwrite(OutputType format, MockServerClient mock) throws JsonProcessingException {

        mock.when(
                request().withMethod("GET").withPath("/user-info"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/user/1264/workspaces"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("workspaces/workspaces_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/orgs/27736513644467/workspaces/75887156211589/participants"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("participants/participants_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/orgs/27736513644467/members"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("members/members_list_filter")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("PUT").withPath("/orgs/27736513644467/workspaces/75887156211589/participants/add"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("participants/participant_add")).withContentType(MediaType.APPLICATION_JSON)
        );

        // julio's participant, not jfernandez74's, which the mocked search also returns and lists first
        mock.when(
                request().withMethod("DELETE").withPath("/orgs/27736513644467/workspaces/75887156211589/participants/36791779798370"), exactly(1)
        ).respond(
                response().withStatusCode(204)
        );

        ExecOut out = exec(format, mock, "participants", "add", "--overwrite", "-w", "75887156211589", "-n", "julio", "-t", "MEMBER");

        assertOutput(format, out, new ParticipantAdded(parseJson("{\n" +
                "    \"participantId\": 110330443206779,\n" +
                "    \"memberId\": 80726606082762,\n" +
                "    \"userName\": \"julio\",\n" +
                "    \"firstName\": null,\n" +
                "    \"lastName\": null,\n" +
                "    \"email\": \"user@seqera.io\",\n" +
                "    \"orgRole\": \"member\",\n" +
                "    \"teamId\": null,\n" +
                "    \"teamName\": null,\n" +
                "    \"wspRole\": \"launch\",\n" +
                "    \"type\": \"MEMBER\",\n" +
                "    \"teamAvatarUrl\": null,\n" +
                "    \"userAvatarUrl\": null\n" +
                "  }", ParticipantResponseDto.class), "workspace1", List.of()));
    }

    @Test
    void testDeleteMemberParticipantIgnoresPartialMatches(MockServerClient mock) throws JsonProcessingException {
        mock.when(
                request().withMethod("GET").withPath("/user-info"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/user/1264/workspaces"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("workspaces/workspaces_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        // The search matches 'dan' inside 'aidan', and sorts aidan first
        mock.when(
                request().withMethod("GET").withPath("/orgs/27736513644467/workspaces/75887156211589/participants").withQueryStringParameter("search", "dan"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(prettyJson(new ListParticipantsResponse().totalSize(2L).participants(List.of(
                        new ParticipantResponseDto().participantId(1L).memberId(11L).userName("aidan").email("aidan@seqera.io").type(ParticipantType.MEMBER).wspRole("launch"),
                        new ParticipantResponseDto().participantId(2L).memberId(22L).userName("dan").email("dan@seqera.io").type(ParticipantType.MEMBER).wspRole("launch")
                )))).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("DELETE").withPath("/orgs/27736513644467/workspaces/75887156211589/participants/2"), exactly(1)
        ).respond(
                response().withStatusCode(204)
        );

        ExecOut out = exec(OutputType.console, mock, "participants", "delete", "-w", "75887156211589", "-n", "dan", "-t", "MEMBER");
        assertOutput(OutputType.console, out, new ParticipantDeleted("dan", "workspace1"));
    }

    @Test
    void testAddMemberParticipantIgnoresPartialMatches(MockServerClient mock) throws JsonProcessingException {
        mock.when(
                request().withMethod("GET").withPath("/user-info"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/user/1264/workspaces"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("workspaces/workspaces_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/orgs/27736513644467/members").withQueryStringParameter("search", "dan"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(prettyJson(new ListMembersResponse().totalSize(2L).members(List.of(
                        new MemberDbDto().memberId(11L).userName("aidan").email("aidan@seqera.io").role(OrgRole.member),
                        new MemberDbDto().memberId(22L).userName("dan").email("dan@seqera.io").role(OrgRole.member)
                )))).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("PUT").withPath("/orgs/27736513644467/workspaces/75887156211589/participants/add")
                        .withBody(json("{\"memberId\": 22}")), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("participants/participant_add")).withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(OutputType.console, mock, "participants", "add", "-w", "75887156211589", "-n", "dan", "-t", "MEMBER");

        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testAddServiceAccountParticipant(OutputType format, MockServerClient mock) throws JsonProcessingException {
        mock.when(
                request().withMethod("GET").withPath("/user-info"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/user/1264/workspaces"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("workspaces/workspaces_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/orgs/27736513644467/members"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("{\"members\": [], \"totalSize\": 0}").withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/orgs/27736513644467/service-accounts"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("{\"serviceAccounts\": [{\"id\": 11, \"name\": \"ci-bot\", \"memberId\": 21}], \"totalSize\": 1}").withContentType(MediaType.APPLICATION_JSON)
        );

        String participant = "{\"participantId\": 31, \"memberId\": 21, \"userName\": \"ci-bot\", \"orgRole\": \"service_account\", \"wspRole\": \"view\", \"type\": \"MEMBER\"}";

        mock.when(
                request().withMethod("PUT").withPath("/orgs/27736513644467/workspaces/75887156211589/participants/add")
                        .withBody(json("{\"memberId\": 21}")), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("{\"participant\": " + participant + "}").withContentType(MediaType.APPLICATION_JSON)
        );

        ExecOut out = exec(format, mock, "participants", "add", "-w", "75887156211589", "-n", "ci-bot", "-t", "MEMBER");

        assertOutput(format, out, new ParticipantAdded(parseJson(participant, ParticipantResponseDto.class), "workspace1", List.of()));
    }

    @Test
    void testDeleteMatchesExactName(MockServerClient mock) {
        mock.when(
                request().withMethod("GET").withPath("/user-info"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("GET").withPath("/user/1264/workspaces"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody(loadResource("workspaces/workspaces_list")).withContentType(MediaType.APPLICATION_JSON)
        );

        // The server search matches substrings, so it returns 'ci-bot-staging' before 'ci-bot'
        mock.when(
                request().withMethod("GET").withPath("/orgs/27736513644467/workspaces/75887156211589/participants").withQueryStringParameter("search", "ci-bot"), exactly(1)
        ).respond(
                response().withStatusCode(200).withBody("{\"participants\": [" +
                        "{\"participantId\": 31, \"memberId\": 21, \"userName\": \"ci-bot-staging\", \"type\": \"MEMBER\"}," +
                        "{\"participantId\": 32, \"memberId\": 22, \"userName\": \"ci-bot\", \"type\": \"MEMBER\"}" +
                        "], \"totalSize\": 2}").withContentType(MediaType.APPLICATION_JSON)
        );

        mock.when(
                request().withMethod("DELETE").withPath("/orgs/27736513644467/workspaces/75887156211589/participants/32"), exactly(1)
        ).respond(
                response().withStatusCode(204)
        );

        ExecOut out = exec(mock, "participants", "delete", "-w", "75887156211589", "-n", "ci-bot", "-t", "MEMBER");

        assertEquals("", out.stdErr);
        assertEquals(new ParticipantDeleted("ci-bot", "workspace1").toString(), out.stdOut);
        assertEquals(0, out.exitCode);
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testAddMemberWithBudgets(OutputType format, MockServerClient mock) throws JsonProcessingException {
        mock.when(request().withMethod("GET").withPath("/user-info"), exactly(1))
                .respond(response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON));
        mock.when(request().withMethod("GET").withPath("/user/1264/workspaces"), exactly(1))
                .respond(response().withStatusCode(200).withBody(loadResource("workspaces/workspaces_list")).withContentType(MediaType.APPLICATION_JSON));
        mock.when(request().withMethod("GET").withPath("/orgs/27736513644467/members").withQueryStringParameter("search", "julio"), exactly(1))
                .respond(response().withStatusCode(200).withBody(loadResource("members/members_list_filter")).withContentType(MediaType.APPLICATION_JSON));
        // Platform adds the participant and reports each budget it could not set
        String added = """
                {"participant": {"participantId": 110330443206779, "memberId": 255080245994226, "userName": "julio",
                                 "email": "julio@seqera.io", "orgRole": "member", "wspRole": "launch", "type": "MEMBER"},
                 "budgetErrors": [{"type": "TOKENS", "message": "Missing permission to set member budgets"}]}
                """;
        mock.when(request().withMethod("PUT").withPath("/orgs/27736513644467/workspaces/75887156211589/participants/add")
                        .withBody(json("""
                                {"memberId": 255080245994226,
                                 "budgets": [{"type": "CPU_HOURS", "amount": 100}, {"type": "TOKENS", "amount": 5000}]}
                                """, MatchType.STRICT)), exactly(1))
                .respond(response().withStatusCode(200).withBody(added).withContentType(MediaType.APPLICATION_JSON));

        ExecOut out = exec(format, mock, "participants", "add", "-w", "75887156211589", "-n", "julio", "-t", "MEMBER",
                "--budget", "CPU_HOURS=100", "--budget", "TOKENS=5000");

        // Added, but not every budget was set: the output goes to stdout as usual, with a failing exit code
        ParticipantAdded expected = new ParticipantAdded(parseJson(added, AddParticipantResponse.class).getParticipant(), "workspace1",
                List.of(new MemberBudgetError().type(BudgetType.TOKENS).message("Missing permission to set member budgets")));
        StringWriter expectedOut = new StringWriter();
        ResponseHelper.outputFormat(new PrintWriter(expectedOut), expected, format);
        assertEquals("", out.stdErr);
        assertEquals(chop(expectedOut.toString()), out.stdOut);
        assertEquals(1, out.exitCode);
    }

    @Test
    void testBudgetErrorMessageIsPrintedAsIs() {
        ParticipantResponseDto participant = new ParticipantResponseDto().type(ParticipantType.MEMBER).userName("julio").wspRole("launch");

        String out = new ParticipantAdded(participant, "workspace1",
                List.of(new MemberBudgetError().type(BudgetType.TOKENS).message("Not allowed |@ here\u001b[2J"))).toString();

        assertTrue(out.contains("TOKENS budget was not set: Not allowed |@ here[2J"), out);
    }

    @Test
    void testAddTeamWithBudgetsIsRefused(MockServerClient mock) {
        ExecOut out = exec(mock, "participants", "add", "-w", "75887156211589", "-n", "team-a", "-t", "TEAM", "--budget", "CPU_HOURS=100");

        assertEquals(errorMessage(out.app, new TowerException("Budgets can only be given to a member or collaborator, not to a team")), out.stdErr);
        assertEquals(1, out.exitCode);
    }

    @Test
    void testAddWithBudgetsAndOverwriteIsRefused(MockServerClient mock) {
        // MockServer isn't reset between the tests of this class: compare the recorded requests instead
        int requestsBefore = mock.retrieveRecordedRequests(request()).length;

        ExecOut out = exec(mock, "participants", "add", "-w", "75887156211589", "-n", "julio", "-t", "MEMBER", "--overwrite", "--budget", "CPU_HOURS=100");

        assertEquals(errorMessage(out.app, new TowerException("--budget can't be combined with --overwrite: remove the participant first with 'tw participants delete'")), out.stdErr);
        assertEquals(1, out.exitCode);
        // Refused before any request, so the participant is never removed
        assertEquals(requestsBefore, mock.retrieveRecordedRequests(request()).length);
    }
}
