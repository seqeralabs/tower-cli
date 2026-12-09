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

package io.seqera.tower.cli.commands.participants;

import io.seqera.tower.ApiException;
import io.seqera.tower.cli.commands.global.WorkspaceRequiredOptions;
import io.seqera.tower.cli.exceptions.MemberNotFoundException;
import io.seqera.tower.cli.exceptions.ParticipantNotFoundException;
import io.seqera.tower.cli.exceptions.TowerException;
import io.seqera.tower.cli.responses.Response;
import io.seqera.tower.cli.responses.participants.ParticipantAdded;
import io.seqera.tower.model.AddParticipantRequest;
import io.seqera.tower.model.AddParticipantResponse;
import io.seqera.tower.model.BudgetType;
import io.seqera.tower.model.MemberBudgetAmount;
import io.seqera.tower.model.ParticipantType;
import io.seqera.tower.model.ServiceAccountDto;
import picocli.CommandLine;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@CommandLine.Command(
        name = "add",
        description = "Add a workspace participant"
)
public class AddCmd extends AbstractParticipantsCmd {

    @CommandLine.Option(names = {"-n", "--name"}, description = "Team name, username or email for existing organization member, or service account name.", required = true)
    public String name;

    @CommandLine.Option(names = {"-t", "--type"}, description = "Type of participant (MEMBER, COLLABORATOR or TEAM).", required = true)
    public ParticipantType type;

    @CommandLine.Mixin
    public WorkspaceRequiredOptions workspace;

    @CommandLine.Option(names = {"--overwrite"}, description = "Overwrite the participant if it already exists.", defaultValue = "false")
    public Boolean overwrite;

    @CommandLine.Option(names = {"--budget"}, paramLabel = "TYPE=AMOUNT", description = "Monthly budget to give a new member or collaborator, in whole CPU hours or tokens, e.g. CPU_HOURS=100. Repeat for each budget type. Needs permission to set member budgets in the workspace, and Platform API 1.282.0 or later.")
    public Map<BudgetType, Long> budgets;

    @Override
    protected Response exec() throws ApiException, IOException {
        validateBudgets();
        AddParticipantRequest request = new AddParticipantRequest();

        Long wspId = workspaceId(workspace.workspace);

        if (Objects.equals(type, ParticipantType.MEMBER)) {
            try {
                request.setMemberId(findOrganizationMemberByName(orgId(wspId), name).getMemberId());
            } catch (MemberNotFoundException e) {
                ServiceAccountDto serviceAccount = tryFindServiceAccount(orgId(wspId), name);
                if (serviceAccount != null) {
                    request.setMemberId(serviceAccount.getMemberId());
                } else {
                    request.setUserNameOrEmail(name);
                }
            }
        } else if (Objects.equals(type, ParticipantType.TEAM)) {
            request.setTeamId(findOrganizationTeamByName(orgId(wspId), name).getTeamId());
        } else if (Objects.equals(type, ParticipantType.COLLABORATOR)) {
            try {
                request.setMemberId(findOrganizationCollaboratorByName(orgId(wspId), name).getMemberId());
            } catch (MemberNotFoundException e) {
                request.setUserNameOrEmail(name);
            }
        } else {
            throw new TowerException("Unknown participant candidate type provided.");
        }

        if (budgets != null) {
            request.setBudgets(memberBudgets());
        }

        if (overwrite) tryDeleteParticipant(wspId, name, type);

        AddParticipantResponse response = workspacesApi().createWorkspaceParticipant(orgId(wspId), wspId, request);

        return new ParticipantAdded(response.getParticipant(), workspaceName(wspId), response.getBudgetErrors());
    }

    private void validateBudgets() throws TowerException {
        if (budgets == null) {
            return;
        }
        if (type == ParticipantType.TEAM) {
            throw new TowerException("Budgets can only be given to a member or collaborator, not to a team");
        }
        // Platform checks the budgets only after --overwrite has removed the participant: a refused budget would leave them out
        if (overwrite) {
            throw new TowerException("--budget can't be combined with --overwrite: remove the participant first with 'tw participants delete'");
        }
        if (budgets.values().stream().anyMatch(amount -> amount < 0)) {
            throw new TowerException("The budget amount must be zero or more");
        }
    }

    private List<MemberBudgetAmount> memberBudgets() {
        return budgets.entrySet().stream()
                .map(budget -> new MemberBudgetAmount().type(budget.getKey()).amount(budget.getValue()))
                .toList();
    }

    // Service accounts aren't returned by the organization members list, and the platform rejects
    // them by user name, so they must be added by their member ID
    private ServiceAccountDto tryFindServiceAccount(Long orgId, String name) {
        if (name.contains("@")) return null;
        try {
            return findServiceAccountByName(orgId, name);
        } catch (ApiException ignored) {
            // Service accounts disabled or not visible to the caller: fall back to adding by user name
            return null;
        }
    }

    private void tryDeleteParticipant(Long wspId, String participantName, ParticipantType type) throws ApiException {
        try {
            deleteParticipantByNameAndType(wspId, participantName, type);
        }catch (ParticipantNotFoundException ignored) {}
    }
}
