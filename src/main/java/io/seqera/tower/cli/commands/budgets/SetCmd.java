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
import io.seqera.tower.cli.exceptions.TowerException;
import io.seqera.tower.cli.responses.Response;
import io.seqera.tower.cli.responses.budgets.BudgetSet;
import io.seqera.tower.model.BudgetType;
import io.seqera.tower.model.UpdateBudgetRequest;
import io.seqera.tower.model.UpdateBudgetResponse;
import picocli.CommandLine.Command;
import picocli.CommandLine.Mixin;
import picocli.CommandLine.Option;

@Command(
        name = "set",
        description = "Set the monthly budget of an organization, a workspace, or a member or agent of a workspace"
)
public class SetCmd extends AbstractBudgetsCmd {

    @Mixin
    public BudgetScopeOptions scope;

    @Mixin
    public BudgetHolderOptions holder;

    @Option(names = {"-t", "--type"}, description = TYPE_DESCRIPTION, required = true)
    public BudgetType type;

    @Option(names = {"-a", "--amount"}, description = "Monthly budget in whole CPU hours or tokens, per calendar month (UTC).", required = true)
    public Long amount;

    @Option(names = {"-r", "--reason"}, description = "Why the budget changes, kept in the budget change history (at most 1000 characters). Recorded only when the amount changes.")
    public String reason;

    @Override
    protected Response exec() throws ApiException {
        if (amount < 0) {
            throw new TowerException("The budget amount must be zero or more");
        }
        BudgetTarget target = target(scope, holder);

        UpdateBudgetResponse response = setBudget(target, budgetRequest());

        return new BudgetSet(target.description(), type, response);
    }

    private UpdateBudgetRequest budgetRequest() {
        UpdateBudgetRequest request = new UpdateBudgetRequest().amount(amount);
        // The reason is nullable: set it only when given, so no explicit null is sent
        if (reason != null) {
            request.setReason(reason);
        }
        return request;
    }

    private UpdateBudgetResponse setBudget(BudgetTarget target, UpdateBudgetRequest request) throws ApiException {
        if (target.isOrganization()) {
            return budgetsApi().updateBudget(target.orgId(), type, request);
        }
        if (target.isHolder()) {
            return budgetsApi().updateHolderBudget(target.orgId(), target.workspaceId(), type, target.holderType(), target.holderId(), request);
        }
        return budgetsApi().updateWorkspaceBudget(target.orgId(), target.workspaceId(), type, request);
    }
}
