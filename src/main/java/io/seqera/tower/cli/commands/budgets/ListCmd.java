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
import io.seqera.tower.cli.responses.budgets.OrganizationBudgetsList;
import io.seqera.tower.cli.responses.budgets.WorkspaceBudgetsList;
import picocli.CommandLine.Command;
import picocli.CommandLine.Mixin;
import picocli.CommandLine.Option;

@Command(
        name = "list",
        description = "List the budgets of an organization and its workspaces, or of a workspace and its members and agents, with their usage in a month"
)
public class ListCmd extends AbstractBudgetsCmd {

    @Mixin
    public BudgetScopeOptions scope;

    @Option(names = {"--month"}, description = MONTH_DESCRIPTION)
    public String month;

    @Override
    protected Response exec() throws ApiException {
        String yearMonth = month(month);
        BudgetTarget target = target(scope);

        if (target.isOrganization()) {
            return new OrganizationBudgetsList(target.scopeName(), budgetsApi().listBudgets(target.orgId(), yearMonth));
        }
        return new WorkspaceBudgetsList(target.scopeName(), budgetsApi().listWorkspaceBudgets(target.orgId(), target.workspaceId(), yearMonth));
    }
}
