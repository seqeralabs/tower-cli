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
import io.seqera.tower.cli.responses.Response;
import io.seqera.tower.cli.responses.budgets.BudgetDeleted;
import io.seqera.tower.model.BudgetType;
import picocli.CommandLine.Command;
import picocli.CommandLine.Mixin;
import picocli.CommandLine.Option;

@Command(
        name = "delete",
        description = "Remove the monthly budget of an organization, a workspace, or a member or agent of a workspace"
)
public class DeleteCmd extends AbstractBudgetsCmd {

    @Mixin
    public BudgetScopeOptions scope;

    @Mixin
    public BudgetHolderOptions holder;

    @Option(names = {"-t", "--type"}, description = TYPE_DESCRIPTION, required = true)
    public BudgetType type;

    @Option(names = {"-r", "--reason"}, description = "Why the budget is removed, kept in the budget change history (at most 1000 characters).")
    public String reason;

    @Override
    protected Response exec() throws ApiException {
        BudgetTarget target = target(scope, holder);

        deleteBudget(target);

        return new BudgetDeleted(target.description(), type);
    }

    private void deleteBudget(BudgetTarget target) throws ApiException {
        if (target.isOrganization()) {
            budgetsApi().deleteBudget(target.orgId(), type, reason);
            return;
        }
        if (target.isHolder()) {
            budgetsApi().deleteHolderBudget(target.orgId(), target.workspaceId(), type, target.holderType(), target.holderId(), reason);
            return;
        }
        budgetsApi().deleteWorkspaceBudget(target.orgId(), target.workspaceId(), type, reason);
    }
}
