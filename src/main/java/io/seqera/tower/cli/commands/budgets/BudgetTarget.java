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

import io.seqera.tower.model.BudgetHolderType;
import jakarta.annotation.Nullable;

import java.util.Objects;

/**
 * What a budget belongs to: an organization, a workspace, or a member or agent of a workspace.
 *
 * @param scopeName   the organization name, or the workspace reference ("[org / workspace]")
 * @param workspaceId null for the organization
 * @param holderType  null for the organization and the workspace
 * @param holderId    user id of a member or agent id of an agent; null without a holder
 * @param holderName  user name of a member or name of an agent; null without a holder
 */
record BudgetTarget(Long orgId, String scopeName, @Nullable Long workspaceId,
                    @Nullable BudgetHolderType holderType, @Nullable String holderId, @Nullable String holderName) {

    static BudgetTarget organization(Long orgId, String orgName) {
        return new BudgetTarget(orgId, orgName, null, null, null, null);
    }

    static BudgetTarget workspace(Long orgId, Long workspaceId, String workspaceRef) {
        return new BudgetTarget(orgId, workspaceRef, workspaceId, null, null, null);
    }

    BudgetTarget member(Long userId, String userName) {
        return holder(BudgetHolderType.USER, String.valueOf(userId), userName);
    }

    BudgetTarget agent(String agentId, String agentName) {
        return holder(BudgetHolderType.AGENT, agentId, agentName);
    }

    private BudgetTarget holder(BudgetHolderType type, String id, String name) {
        Objects.requireNonNull(workspaceId, "Member and agent budgets belong to a workspace");
        return new BudgetTarget(orgId, scopeName, workspaceId, type, id, name);
    }

    boolean isOrganization() {
        return workspaceId == null;
    }

    boolean isHolder() {
        return holderType != null;
    }

    /** How messages name the target, e.g. "member 'jordi' of workspace [org / workspace]". */
    String description() {
        if (isOrganization()) {
            return String.format("organization '%s'", scopeName);
        }
        if (holderType == BudgetHolderType.USER) {
            return String.format("member '%s' of workspace %s", holderName, scopeName);
        }
        if (holderType == BudgetHolderType.AGENT) {
            return String.format("agent '%s' of workspace %s", holderName, scopeName);
        }
        return String.format("workspace %s", scopeName);
    }
}
