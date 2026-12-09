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

package io.seqera.tower.cli.commands.budgets;

import io.seqera.tower.ApiException;
import io.seqera.tower.cli.commands.AbstractApiCmd;
import io.seqera.tower.cli.exceptions.MemberNotFoundException;
import io.seqera.tower.cli.exceptions.TowerException;
import io.seqera.tower.model.AgentDbDto;
import io.seqera.tower.model.MemberDbDto;
import io.seqera.tower.model.OrgAndWorkspaceDto;
import jakarta.annotation.Nullable;
import picocli.CommandLine.Command;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;

@Command
public abstract class AbstractBudgetsCmd extends AbstractApiCmd {

    private static final int HTTP_FORBIDDEN = 403;

    static final String TYPE_DESCRIPTION = "Budget type: ${COMPLETION-CANDIDATES}.";
    static final String MONTH_DESCRIPTION = "Calendar month (UTC) as YYYY-MM (default: the current month).";
    static final String REASON_DESCRIPTION = "Why the budget changes, kept in the budget change history (at most 1000 characters).";

    protected BudgetTarget target(BudgetScopeOptions scope) throws ApiException {
        if (scope.organization == null) {
            return workspaceTarget(scope.workspace);
        }
        if (getSpec().commandLine().getParseResult().hasMatchedOption("--workspace")) {
            throw new TowerException("Specify either the organization (--organization) or the workspace (--workspace), not both");
        }
        OrgAndWorkspaceDto organization = findOrganizationByRef(scope.organization);
        return BudgetTarget.organization(organization.getOrgId(), organization.getOrgName());
    }

    protected BudgetTarget target(BudgetScopeOptions scope, BudgetHolderOptions holderOptions) throws ApiException {
        BudgetHolderOptions.Holder holder = holderOptions.holder;
        if (holder == null) {
            return target(scope);
        }
        if (scope.organization != null) {
            throw new TowerException("Member and agent budgets belong to a workspace: specify it with --workspace instead of --organization");
        }
        BudgetTarget workspace = workspaceTarget(scope.workspace);
        if (holder.member != null) {
            MemberDbDto member = findMemberOrCollaborator(workspace.orgId(), holder.member);
            return workspace.member(member.getUserId(), member.getUserName());
        }
        if (holder.memberId != null) {
            return workspace.member(holder.memberId, String.valueOf(holder.memberId));
        }
        if (holder.agent != null) {
            AgentDbDto agent = findAgentByName(holder.agent, workspace.workspaceId());
            return workspace.agent(agent.getId(), agent.getName());
        }
        return workspace.agent(holder.agentId, holder.agentId);
    }

    protected BudgetTarget workspaceTarget(String workspaceRef) throws ApiException {
        if (workspaceRef == null) {
            throw new TowerException("Specify the organization (--organization) or the workspace (--workspace)");
        }
        Long wspId = workspaceId(workspaceRef);
        return BudgetTarget.workspace(orgId(wspId), wspId, workspaceRef(wspId));
    }

    /** Checks a --month value before any call, so a malformed one fails with the expected format and no request. */
    @Nullable
    protected static String month(@Nullable String value) throws TowerException {
        if (value == null) {
            return null;
        }
        try {
            return YearMonth.parse(value).toString();
        } catch (DateTimeParseException e) {
            throw new TowerException(String.format("Invalid month '%s': use the YYYY-MM format, e.g. 2026-11", value));
        }
    }

    // Only organization owners may list the organization members and collaborators, while workspace owners and admins
    // may set member budgets too: tell them how to name the member without that list
    private MemberDbDto findMemberOrCollaborator(Long orgId, String name) throws ApiException {
        try {
            return findOrganizationMemberOrCollaborator(orgId, name);
        } catch (ApiException e) {
            if (e.getCode() != HTTP_FORBIDDEN) {
                throw e;
            }
            throw new TowerException(String.format("Looking up member '%s' by name needs the organization owner role: give their user ID with --member-id instead", name));
        }
    }

    // Platform takes any user with access to the workspace, which includes collaborators
    private MemberDbDto findOrganizationMemberOrCollaborator(Long orgId, String name) throws ApiException {
        try {
            return findOrganizationMemberByName(orgId, name);
        } catch (MemberNotFoundException e) {
            return findOrganizationCollaboratorByName(orgId, name);
        }
    }
}
