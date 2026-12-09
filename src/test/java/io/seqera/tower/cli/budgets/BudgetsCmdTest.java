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

package io.seqera.tower.cli.budgets;

import com.fasterxml.jackson.core.JsonProcessingException;
import io.seqera.tower.ApiException;
import io.seqera.tower.cli.BaseCmdTest;
import io.seqera.tower.cli.commands.enums.OutputType;
import io.seqera.tower.cli.exceptions.TowerException;
import io.seqera.tower.cli.responses.budgets.BudgetChangesList;
import io.seqera.tower.cli.responses.budgets.BudgetCheck;
import io.seqera.tower.cli.responses.budgets.BudgetDeleted;
import io.seqera.tower.cli.responses.budgets.BudgetSet;
import io.seqera.tower.cli.responses.budgets.BudgetStatement;
import io.seqera.tower.cli.responses.budgets.OrganizationBudgetsList;
import io.seqera.tower.cli.responses.budgets.WorkspaceBudgetsList;
import io.seqera.tower.cli.utils.PaginationInfo;
import io.seqera.tower.model.BudgetType;
import io.seqera.tower.model.CheckWorkspaceBudgetsResponse;
import io.seqera.tower.model.ListBudgetChangesResponse;
import io.seqera.tower.model.ListBudgetChangesResponseBudgetChange;
import io.seqera.tower.model.ListBudgetsResponse;
import io.seqera.tower.model.ListWorkspaceBudgetsResponse;
import io.seqera.tower.model.UpdateBudgetResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockserver.client.MockServerClient;
import org.mockserver.matchers.MatchType;
import org.mockserver.model.MediaType;

import java.util.List;

import static io.seqera.tower.cli.utils.JsonHelper.parseJson;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockserver.matchers.Times.exactly;
import static org.mockserver.model.HttpRequest.request;
import static org.mockserver.model.HttpResponse.response;
import static org.mockserver.model.JsonBody.json;
import static org.mockserver.verify.VerificationTimes.never;

class BudgetsCmdTest extends BaseCmdTest {

    private static final String ORG_ID = "27736513644467";
    private static final String WSP_ID = "75887156211589";
    private static final String WSP_REF = "[organization1 / workspace1]";
    private static final String ORG_PATH = "/orgs/" + ORG_ID;
    private static final String WSP_PATH = ORG_PATH + "/workspaces/" + WSP_ID;

    private static final String ORGANIZATION_BUDGETS = """
            {
              "periodStart": "2026-11-01T00:00:00Z",
              "periodEnd": "2026-12-01T00:00:00Z",
              "organization": [
                {"type": "CPU_HOURS", "amount": 1000, "used": 250.456, "remaining": 749.544, "exceeded": false,
                 "countingFrom": "2026-11-01T00:00:00Z", "updatedAt": "2026-11-03T10:00:00Z"},
                {"type": "TOKENS", "amount": null, "used": 1200, "remaining": null, "exceeded": false}
              ],
              "workspaces": [
                {"workspaceId": 75887156211589, "workspaceName": "workspace1", "workspaceFullName": "organization1/workspace1",
                 "budgets": [{"type": "CPU_HOURS", "amount": 100, "used": 120.5, "remaining": -20.5, "exceeded": true}]}
              ]
            }
            """;

    private static final String WORKSPACE_BUDGETS = """
            {
              "periodStart": "2026-12-01T00:00:00Z",
              "periodEnd": "2027-01-01T00:00:00Z",
              "workspace": [{"type": "CPU_HOURS", "amount": 100, "used": 40, "remaining": 60, "exceeded": false}],
              "holdersUsage": [{"type": "CPU_HOURS", "members": 30, "agents": 10}],
              "holders": [
                {"holderType": "USER", "holderId": "1264", "name": "jordi", "email": "jordi@seqera.io", "workspaceRoles": ["owner"],
                 "budgets": [{"type": "CPU_HOURS", "amount": 50, "used": 30, "remaining": 20, "exceeded": false}]},
                {"holderType": "AGENT", "holderId": "agt_1", "name": "fix-failed-runs",
                 "budgets": [{"type": "CPU_HOURS", "amount": null, "used": 10, "remaining": null, "exceeded": false}]}
              ]
            }
            """;

    private static final String BUDGET_SET = """
            {"type": "CPU_HOURS", "amount": 100, "workspaceId": 75887156211589,
             "createdAt": "2026-12-01T10:00:00Z", "updatedAt": "2026-12-04T10:00:00Z"}
            """;

    private static final String MEMBERS = """
            {"members": [
              {"memberId": 11, "userId": 99, "userName": "jordi2", "email": "jordi2@seqera.io", "role": "member"},
              {"memberId": 12, "userId": 1264, "userName": "jordi", "email": "jordi@seqera.io", "role": "owner"}
            ], "totalSize": 2}
            """;

    private static final String AGENTS = """
            {"agents": [{"id": "agt_1", "name": "fix-failed-runs", "workspaceId": 75887156211589}], "totalSize": 1}
            """;

    @BeforeEach
    void init(MockServerClient mock) {
        mock.reset();
        mock.when(request().withMethod("GET").withPath("/user-info"))
                .respond(response().withStatusCode(200).withBody(loadResource("user")).withContentType(MediaType.APPLICATION_JSON));
        mock.when(request().withMethod("GET").withPath("/user/1264/workspaces"))
                .respond(response().withStatusCode(200).withBody(loadResource("workspaces/workspaces_list")).withContentType(MediaType.APPLICATION_JSON));
    }

    private static void respondJson(MockServerClient mock, org.mockserver.model.HttpRequest request, String body) {
        mock.when(request, exactly(1)).respond(response().withStatusCode(200).withBody(body).withContentType(MediaType.APPLICATION_JSON));
    }

    private static void respondNoContent(MockServerClient mock, org.mockserver.model.HttpRequest request) {
        mock.when(request, exactly(1)).respond(response().withStatusCode(204));
    }

    private static UpdateBudgetResponse budgetSet() throws JsonProcessingException {
        return parseJson(BUDGET_SET, UpdateBudgetResponse.class);
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testListOrganization(OutputType format, MockServerClient mock) throws JsonProcessingException {
        respondJson(mock, request().withMethod("GET").withPath(ORG_PATH + "/budgets").withQueryStringParameter("month", "2026-11"), ORGANIZATION_BUDGETS);

        ExecOut out = exec(format, mock, "budgets", "list", "-o", "organization1", "--month", "2026-11");

        assertOutput(format, out, new OrganizationBudgetsList("organization1", parseJson(ORGANIZATION_BUDGETS, ListBudgetsResponse.class)));
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testListWorkspace(OutputType format, MockServerClient mock) throws JsonProcessingException {
        respondJson(mock, request().withMethod("GET").withPath(WSP_PATH + "/budgets"), WORKSPACE_BUDGETS);

        ExecOut out = exec(format, mock, "budgets", "list", "-w", WSP_ID);

        assertOutput(format, out, new WorkspaceBudgetsList(WSP_REF, parseJson(WORKSPACE_BUDGETS, ListWorkspaceBudgetsResponse.class)));
    }

    @Test
    void testListRejectsOrganizationAndWorkspace(MockServerClient mock) {
        ExecOut out = exec(mock, "budgets", "list", "-o", "organization1", "-w", WSP_ID);

        assertEquals(errorMessage(out.app, new TowerException("Specify either the organization (--organization) or the workspace (--workspace), not both")), out.stdErr);
        assertEquals(1, out.exitCode);
    }

    @Test
    void testListRejectsMalformedMonth(MockServerClient mock) {
        ExecOut out = exec(mock, "budgets", "list", "-o", "organization1", "--month", "11-2026");

        assertEquals(errorMessage(out.app, new TowerException("Invalid month '11-2026': use the YYYY-MM format, e.g. 2026-11")), out.stdErr);
        assertEquals(1, out.exitCode);
        mock.verify(request().withPath(ORG_PATH + "/budgets"), never());
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testSetOrganizationBudget(OutputType format, MockServerClient mock) throws JsonProcessingException {
        respondJson(mock, request().withMethod("PUT").withPath(ORG_PATH + "/budgets/TOKENS")
                .withBody(json("{\"amount\": 5000000, \"reason\": \"Q4 cap\"}", MatchType.STRICT)), BUDGET_SET);

        ExecOut out = exec(format, mock, "budgets", "set", "-o", ORG_ID, "-t", "TOKENS", "-a", "5000000", "-r", "Q4 cap");

        assertOutput(format, out, new BudgetSet("organization 'organization1'", BudgetType.TOKENS, budgetSet()));
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testSetWorkspaceBudgetWithoutReason(OutputType format, MockServerClient mock) throws JsonProcessingException {
        // STRICT: no reason given means no reason sent, not an explicit null
        respondJson(mock, request().withMethod("PUT").withPath(WSP_PATH + "/budgets/CPU_HOURS")
                .withBody(json("{\"amount\": 100}", MatchType.STRICT)), BUDGET_SET);

        ExecOut out = exec(format, mock, "budgets", "set", "-w", WSP_ID, "-t", "cpu_hours", "-a", "100");

        assertOutput(format, out, new BudgetSet("workspace " + WSP_REF, BudgetType.CPU_HOURS, budgetSet()));
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testSetMemberBudget(OutputType format, MockServerClient mock) throws JsonProcessingException {
        // The search matches by substring: only the exact user name may be picked
        respondJson(mock, request().withMethod("GET").withPath(ORG_PATH + "/members").withQueryStringParameter("search", "jordi"), MEMBERS);
        respondJson(mock, request().withMethod("PUT").withPath(WSP_PATH + "/budgets/CPU_HOURS/holders/USER/1264")
                .withBody(json("{\"amount\": 50}")), BUDGET_SET);

        ExecOut out = exec(format, mock, "budgets", "set", "-w", WSP_ID, "--member", "jordi", "-t", "CPU_HOURS", "-a", "50");

        assertOutput(format, out, new BudgetSet("member 'jordi' of workspace " + WSP_REF, BudgetType.CPU_HOURS, budgetSet()));
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testSetCollaboratorBudgetByEmail(OutputType format, MockServerClient mock) throws JsonProcessingException {
        respondJson(mock, request().withMethod("GET").withPath(ORG_PATH + "/members").withQueryStringParameter("search", "ext@example.com"),
                "{\"members\": [], \"totalSize\": 0}");
        respondJson(mock, request().withMethod("GET").withPath(ORG_PATH + "/collaborators").withQueryStringParameter("search", "ext@example.com"),
                "{\"members\": [{\"memberId\": 21, \"userId\": 77, \"userName\": \"ext\", \"email\": \"ext@example.com\", \"role\": \"collaborator\"}], \"totalSize\": 1}");
        respondJson(mock, request().withMethod("PUT").withPath(WSP_PATH + "/budgets/TOKENS/holders/USER/77"), BUDGET_SET);

        ExecOut out = exec(format, mock, "budgets", "set", "-w", WSP_ID, "--member", "ext@example.com", "-t", "TOKENS", "-a", "10");

        assertOutput(format, out, new BudgetSet("member 'ext' of workspace " + WSP_REF, BudgetType.TOKENS, budgetSet()));
    }

    @Test
    void testSetUnknownMember(MockServerClient mock) {
        respondJson(mock, request().withMethod("GET").withPath(ORG_PATH + "/members"), "{\"members\": [], \"totalSize\": 0}");
        respondJson(mock, request().withMethod("GET").withPath(ORG_PATH + "/collaborators"), "{\"members\": [], \"totalSize\": 0}");

        ExecOut out = exec(mock, "budgets", "set", "-w", WSP_ID, "--member", "nobody", "-t", "TOKENS", "-a", "10");

        assertEquals(errorMessage(out.app, new TowerException("Member 'nobody' not found in organization '" + ORG_ID + "'")), out.stdErr);
        assertEquals(1, out.exitCode);
    }

    @Test
    void testSetMemberBudgetByNameNeedsOrganizationOwner(MockServerClient mock) {
        // A workspace owner or admin may set member budgets but not list the organization members
        mock.when(request().withMethod("GET").withPath(ORG_PATH + "/members"))
                .respond(response().withStatusCode(403).withBody("{\"message\": \"Operation not allowed\"}").withContentType(MediaType.APPLICATION_JSON));

        ExecOut out = exec(mock, "budgets", "set", "-w", WSP_ID, "--member", "jordi", "-t", "CPU_HOURS", "-a", "50");

        assertEquals(errorMessage(out.app, new TowerException("Looking up member 'jordi' by name needs the organization owner role: give their user ID with --member-id instead")), out.stdErr);
        assertEquals(1, out.exitCode);
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testSetMemberBudgetById(OutputType format, MockServerClient mock) throws JsonProcessingException {
        respondJson(mock, request().withMethod("PUT").withPath(WSP_PATH + "/budgets/CPU_HOURS/holders/USER/1264")
                .withBody(json("{\"amount\": 50}")), BUDGET_SET);

        ExecOut out = exec(format, mock, "budgets", "set", "-w", WSP_ID, "--member-id", "1264", "-t", "CPU_HOURS", "-a", "50");

        assertOutput(format, out, new BudgetSet("member '1264' of workspace " + WSP_REF, BudgetType.CPU_HOURS, budgetSet()));
        mock.verify(request().withPath(ORG_PATH + "/members"), never());
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testSetAgentBudgetByName(OutputType format, MockServerClient mock) throws JsonProcessingException {
        respondJson(mock, request().withMethod("GET").withPath("/agents")
                .withQueryStringParameter("workspaceId", WSP_ID).withQueryStringParameter("search", "fix-failed-runs"), AGENTS);
        respondJson(mock, request().withMethod("PUT").withPath(WSP_PATH + "/budgets/CPU_HOURS/holders/AGENT/agt_1"), BUDGET_SET);

        ExecOut out = exec(format, mock, "budgets", "set", "-w", WSP_ID, "--agent", "fix-failed-runs", "-t", "CPU_HOURS", "-a", "100");

        assertOutput(format, out, new BudgetSet("agent 'fix-failed-runs' of workspace " + WSP_REF, BudgetType.CPU_HOURS, budgetSet()));
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testSetAgentBudgetById(OutputType format, MockServerClient mock) throws JsonProcessingException {
        respondJson(mock, request().withMethod("PUT").withPath(WSP_PATH + "/budgets/CPU_HOURS/holders/AGENT/agt_1"), BUDGET_SET);

        ExecOut out = exec(format, mock, "budgets", "set", "-w", WSP_ID, "--agent-id", "agt_1", "-t", "CPU_HOURS", "-a", "100");

        assertOutput(format, out, new BudgetSet("agent 'agt_1' of workspace " + WSP_REF, BudgetType.CPU_HOURS, budgetSet()));
        mock.verify(request().withPath("/agents"), never());
    }

    @Test
    void testSetMemberBudgetNeedsWorkspace(MockServerClient mock) {
        ExecOut out = exec(mock, "budgets", "set", "-o", "organization1", "--member", "jordi", "-t", "CPU_HOURS", "-a", "50");

        assertEquals(errorMessage(out.app, new TowerException("Member and agent budgets belong to a workspace: specify it with --workspace instead of --organization")), out.stdErr);
        assertEquals(1, out.exitCode);
        mock.verify(request().withPath("/user/1264/workspaces"), never());
    }

    @Test
    void testSetRejectsMemberAndAgent(MockServerClient mock) {
        ExecOut out = exec(mock, "budgets", "set", "-w", WSP_ID, "--member", "jordi", "--agent-id", "agt_1", "-t", "CPU_HOURS", "-a", "50");

        assertEquals(2, out.exitCode);
    }

    @Test
    void testSetRejectsNegativeAmount(MockServerClient mock) {
        ExecOut out = exec(mock, "budgets", "set", "-w", WSP_ID, "-t", "CPU_HOURS", "-a", "-1");

        assertEquals(errorMessage(out.app, new TowerException("The budget amount must be zero or more")), out.stdErr);
        assertEquals(1, out.exitCode);
    }

    @Test
    void testSetRefusedToServiceAccount(MockServerClient mock) {
        String forbidden = "{\"message\":\"Service accounts and agents cannot set or remove budgets\"}";
        mock.when(request().withMethod("PUT").withPath(WSP_PATH + "/budgets/CPU_HOURS"), exactly(1))
                .respond(response().withStatusCode(403).withBody(forbidden).withContentType(MediaType.APPLICATION_JSON));

        ExecOut out = exec(mock, "budgets", "set", "-w", WSP_ID, "-t", "CPU_HOURS", "-a", "100");

        assertEquals(errorMessage(out.app, new ApiException(403, "", null, forbidden)), out.stdErr);
        assertEquals(1, out.exitCode);
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testDeleteOrganizationBudget(OutputType format, MockServerClient mock) {
        respondNoContent(mock, request().withMethod("DELETE").withPath(ORG_PATH + "/budgets/CPU_HOURS").withQueryStringParameter("reason", "Project ended"));

        ExecOut out = exec(format, mock, "budgets", "delete", "-o", "organization1", "-t", "CPU_HOURS", "-r", "Project ended");

        assertOutput(format, out, new BudgetDeleted("organization 'organization1'", BudgetType.CPU_HOURS));
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testDeleteWorkspaceBudget(OutputType format, MockServerClient mock) {
        respondNoContent(mock, request().withMethod("DELETE").withPath(WSP_PATH + "/budgets/TOKENS"));

        ExecOut out = exec(format, mock, "budgets", "delete", "-w", WSP_ID, "-t", "TOKENS");

        assertOutput(format, out, new BudgetDeleted("workspace " + WSP_REF, BudgetType.TOKENS));
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testDeleteMemberBudget(OutputType format, MockServerClient mock) {
        respondJson(mock, request().withMethod("GET").withPath(ORG_PATH + "/members").withQueryStringParameter("search", "jordi"), MEMBERS);
        respondNoContent(mock, request().withMethod("DELETE").withPath(WSP_PATH + "/budgets/CPU_HOURS/holders/USER/1264"));

        ExecOut out = exec(format, mock, "budgets", "delete", "-w", WSP_ID, "--member", "jordi", "-t", "CPU_HOURS");

        assertOutput(format, out, new BudgetDeleted("member 'jordi' of workspace " + WSP_REF, BudgetType.CPU_HOURS));
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testChangesWorkspace(OutputType format, MockServerClient mock) throws JsonProcessingException {
        String changes = """
                {"changes": [
                  {"id": 3, "action": "UPDATED", "type": "CPU_HOURS", "holderType": "USER", "holderId": "1264", "holderName": "jordi",
                   "workspaceId": 75887156211589, "workspaceName": "workspace1", "previousAmount": 40, "newAmount": 50,
                   "actorUserId": 1264, "actorUserName": "jordi\\u001b[1m", "reason": "More runs\\u001b[2J this month", "createdAt": "2026-12-02T10:00:00Z"},
                  {"id": 2, "action": "CREATED", "type": "CPU_HOURS", "holderType": null, "holderId": null,
                   "workspaceId": 75887156211589, "workspaceName": "workspace1\\u001b[31m", "previousAmount": null, "newAmount": 100,
                   "actorUserId": 7, "actorUserName": null, "reason": null, "createdAt": "2026-12-01T10:00:00Z"}
                ], "totalSize": 12}
                """;
        respondJson(mock, request().withMethod("GET").withPath(WSP_PATH + "/budgets/changes")
                .withQueryStringParameter("type", "CPU_HOURS")
                .withQueryStringParameter("offset", "10")
                .withQueryStringParameter("max", "10"), changes);

        ExecOut out = exec(format, mock, "budgets", "changes", "-w", WSP_ID, "-t", "CPU_HOURS", "--max", "10", "--page", "2");

        assertOutput(format, out, new BudgetChangesList("workspace " + WSP_REF,
                parseJson(changes, ListBudgetChangesResponse.class).getChanges(), PaginationInfo.from(null, 10, 2, 12L)));
        // Reasons and names are written by other users: no control character may reach the terminal
        assertFalse(out.stdOut.contains("\u001b"), out.stdOut);
    }

    @Test
    void testChangesTableCutsLongReasons() {
        String reason = "x".repeat(1000);
        ListBudgetChangesResponseBudgetChange change = new ListBudgetChangesResponseBudgetChange()
                .action("UPDATED").type(BudgetType.CPU_HOURS).newAmount(50L).actorUserName("jordi").reason(reason);
        BudgetChangesList changes = new BudgetChangesList("organization 'organization1'", List.of(change), null);

        String table = changes.toString();

        assertTrue(table.contains("x".repeat(60) + "..."), table);
        assertFalse(table.contains("x".repeat(61)), table);
        // JSON output keeps the reason in full
        assertEquals(reason, changes.changes.get(0).getReason());
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testChangesOrganization(OutputType format, MockServerClient mock) throws JsonProcessingException {
        String changes = """
                {"changes": [
                  {"id": 1, "action": "REMOVED", "type": "TOKENS", "workspaceId": null, "previousAmount": 5000, "newAmount": null,
                   "actorUserId": 1264, "actorUserName": "jordi", "reason": "Unlimited", "createdAt": "2026-11-20T10:00:00Z"}
                ], "totalSize": 1}
                """;
        respondJson(mock, request().withMethod("GET").withPath(ORG_PATH + "/budgets/changes")
                .withQueryStringParameter("offset", "0").withQueryStringParameter("max", "100"), changes);

        ExecOut out = exec(format, mock, "budgets", "changes", "-o", "organization1");

        assertOutput(format, out, new BudgetChangesList("organization 'organization1'",
                parseJson(changes, ListBudgetChangesResponse.class).getChanges(), PaginationInfo.from(null, 1L)));
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testStatementWorkspace(OutputType format, MockServerClient mock) {
        String csv = "level,workspace,holder,type,amount,used\nworkspace,workspace1,,CPU_HOURS,100,40\n";
        mock.when(request().withMethod("GET").withPath(WSP_PATH + "/budgets/statement").withQueryStringParameter("month", "2026-11"), exactly(1))
                .respond(response().withStatusCode(200).withBody(csv)
                        .withHeader("Content-Type", "text/csv")
                        .withHeader("Content-Disposition", "attachment; filename=\"budget-statement-workspace-workspace1-2026-11.csv\""));

        ExecOut out = exec(format, mock, "budgets", "statement", "-w", WSP_ID, "--month", "2026-11");

        assertOutput(format, out, new BudgetStatement(csv));
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testCheckExceeded(OutputType format, MockServerClient mock) throws JsonProcessingException {
        String check = """
                {"exceeded": true, "message": "The CPU hours budget of the organization is used up",
                 "resetsAt": "2027-01-01T00:00:00Z",
                 "budgets": [{"scope": "ORGANIZATION", "type": "CPU_HOURS", "amount": null, "used": null},
                             {"scope": "MEMBER", "type": "CPU_HOURS", "amount": 50, "used": 50.25}]}
                """;
        respondJson(mock, request().withMethod("GET").withPath(WSP_PATH + "/budgets/check"), check);

        ExecOut out = exec(format, mock, "budgets", "check", "-w", WSP_ID);

        assertOutput(format, out, new BudgetCheck(WSP_REF, parseJson(check, CheckWorkspaceBudgetsResponse.class)));
    }

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testCheckWithinBudget(OutputType format, MockServerClient mock) throws JsonProcessingException {
        String check = "{\"exceeded\": false, \"message\": null, \"resetsAt\": null, \"budgets\": []}";
        respondJson(mock, request().withMethod("GET").withPath(WSP_PATH + "/budgets/check"), check);

        ExecOut out = exec(format, mock, "budgets", "check", "-w", WSP_ID);

        assertOutput(format, out, new BudgetCheck(WSP_REF, parseJson(check, CheckWorkspaceBudgetsResponse.class)));
    }
}
