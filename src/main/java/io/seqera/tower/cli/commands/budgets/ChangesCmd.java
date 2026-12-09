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
import io.seqera.tower.cli.commands.global.PaginationOptions;
import io.seqera.tower.cli.responses.Response;
import io.seqera.tower.cli.responses.budgets.BudgetChangesList;
import io.seqera.tower.cli.utils.PaginationInfo;
import io.seqera.tower.model.BudgetType;
import io.seqera.tower.model.ListBudgetChangesResponse;
import picocli.CommandLine.Command;
import picocli.CommandLine.Mixin;
import picocli.CommandLine.Option;

@Command(
        name = "changes",
        description = "List the changes to the budgets of an organization and its workspaces, or of a workspace and its members and agents, newest first. The table cuts long reasons: -o json shows them in full."
)
public class ChangesCmd extends AbstractBudgetsCmd {

    @Mixin
    public BudgetScopeOptions scope;

    @Option(names = {"-t", "--type"}, description = "Only changes to budgets of this type: ${COMPLETION-CANDIDATES}.")
    public BudgetType type;

    @Mixin
    public PaginationOptions paginationOptions;

    @Override
    protected Response exec() throws ApiException {
        Integer max = PaginationOptions.getMax(paginationOptions);
        Integer offset = PaginationOptions.getOffset(paginationOptions, max);
        BudgetTarget target = target(scope);

        ListBudgetChangesResponse response = target.isOrganization()
                ? budgetsApi().listBudgetChanges(target.orgId(), type, null, offset, max)
                : budgetsApi().listWorkspaceBudgetChanges(target.orgId(), target.workspaceId(), type, offset, max);

        return new BudgetChangesList(target.description(), response.getChanges(), PaginationInfo.from(paginationOptions, response.getTotalSize()));
    }
}
