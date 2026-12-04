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
import io.seqera.tower.cli.commands.global.WorkspaceRequiredOptions;
import io.seqera.tower.cli.responses.Response;
import io.seqera.tower.cli.responses.budgets.BudgetCheck;
import picocli.CommandLine.Command;
import picocli.CommandLine.Mixin;

@Command(
        name = "check",
        description = "Check whether a used-up budget would refuse a launch by you, or by the agent whose token you use, in a workspace"
)
public class CheckCmd extends AbstractBudgetsCmd {

    @Mixin
    public WorkspaceRequiredOptions workspace;

    @Override
    protected Response exec() throws ApiException {
        BudgetTarget target = workspaceTarget(workspace.workspace);

        return new BudgetCheck(target.scopeName(), budgetsApi().checkWorkspaceBudgets(target.orgId(), target.workspaceId()));
    }
}
