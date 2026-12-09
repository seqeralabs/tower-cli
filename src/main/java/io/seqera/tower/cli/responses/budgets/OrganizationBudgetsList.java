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

package io.seqera.tower.cli.responses.budgets;

import io.seqera.tower.cli.responses.Response;
import io.seqera.tower.cli.utils.TableList;
import io.seqera.tower.model.BudgetAndUsage;
import io.seqera.tower.model.ListBudgetsResponse;
import io.seqera.tower.model.ListBudgetsResponseWorkspaceBudgets;

import java.io.PrintWriter;
import java.util.List;
import java.util.Objects;

import static io.seqera.tower.cli.responses.budgets.BudgetFormat.TABLE_PREFIX;
import static io.seqera.tower.cli.responses.budgets.BudgetFormat.amount;
import static io.seqera.tower.cli.responses.budgets.BudgetFormat.exceeded;
import static io.seqera.tower.cli.responses.budgets.BudgetFormat.usage;
import static io.seqera.tower.cli.utils.FormatHelper.formatDate;
import static io.seqera.tower.cli.utils.FormatHelper.formatEnum;
import static io.seqera.tower.cli.utils.FormatHelper.formatUntrusted;

public class OrganizationBudgetsList extends Response {

    public final String organizationName;
    public final ListBudgetsResponse budgets;

    public OrganizationBudgetsList(String organizationName, ListBudgetsResponse budgets) {
        this.organizationName = organizationName;
        this.budgets = budgets;
    }

    @Override
    public void toString(PrintWriter out) {
        out.println(ansi(String.format("%n  @|bold Budgets of organization '%s' from %s to %s:|@%n",
                organizationName, formatDate(budgets.getPeriodStart()), formatDate(budgets.getPeriodEnd()))));
        BudgetFormat.printBudgets(out, Objects.requireNonNullElse(budgets.getOrganization(), List.of()));

        out.println(ansi(String.format("%n  @|bold Workspace budgets:|@%n")));
        List<ListBudgetsResponseWorkspaceBudgets> workspaces = Objects.requireNonNullElse(budgets.getWorkspaces(), List.of());
        if (workspaces.isEmpty()) {
            out.println(ansi("    @|yellow No workspace with a budget or usage|@"));
            out.println("");
            return;
        }

        TableList table = new TableList(out, 7, "Workspace ID", "Workspace", "Type", "Amount", "Used", "Remaining", "Exceeded");
        table.setPrefix(TABLE_PREFIX);
        for (ListBudgetsResponseWorkspaceBudgets workspace : workspaces) {
            for (BudgetAndUsage budget : Objects.requireNonNullElse(workspace.getBudgets(), List.<BudgetAndUsage>of())) {
                table.addRow(Objects.toString(workspace.getWorkspaceId(), ""), formatUntrusted(workspace.getWorkspaceName()),
                        formatEnum(budget.getType()), amount(budget.getAmount()), usage(budget.getUsed()),
                        usage(budget.getRemaining()), exceeded(budget.getExceeded()));
            }
        }
        table.print();
        out.println("");
    }
}
