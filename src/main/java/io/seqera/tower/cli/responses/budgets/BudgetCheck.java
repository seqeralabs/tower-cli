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
import io.seqera.tower.model.CheckWorkspaceBudgetsResponse;
import io.seqera.tower.model.ExceededBudget;

import java.io.PrintWriter;
import java.util.List;
import java.util.Objects;

import static io.seqera.tower.cli.responses.budgets.BudgetFormat.TABLE_PREFIX;
import static io.seqera.tower.cli.responses.budgets.BudgetFormat.amount;
import static io.seqera.tower.cli.responses.budgets.BudgetFormat.usage;
import static io.seqera.tower.cli.utils.FormatHelper.formatDate;
import static io.seqera.tower.cli.utils.FormatHelper.formatEnum;
import static io.seqera.tower.cli.utils.FormatHelper.formatUntrusted;

public class BudgetCheck extends Response {

    public final String workspaceRef;
    public final CheckWorkspaceBudgetsResponse check;

    public BudgetCheck(String workspaceRef, CheckWorkspaceBudgetsResponse check) {
        this.workspaceRef = workspaceRef;
        this.check = check;
    }

    @Override
    public void toString(PrintWriter out) {
        if (!Boolean.TRUE.equals(check.getExceeded())) {
            out.println(ansi(String.format("%n  @|yellow No used-up budget refuses a launch in workspace %s|@%n", workspaceRef)));
            return;
        }

        out.println(ansi(String.format("%n  @|bold,red Launches in workspace %s are refused:|@%n", workspaceRef)));
        out.println(TABLE_PREFIX + formatUntrusted(check.getMessage()));
        out.println("");

        // Only organization owners see the amount and usage of the organization budget
        TableList table = new TableList(out, 4, "Budget of", "Type", "Amount", "Used");
        table.setPrefix(TABLE_PREFIX);
        for (ExceededBudget budget : Objects.requireNonNullElse(check.getBudgets(), List.<ExceededBudget>of())) {
            table.addRow(formatEnum(budget.getScope()).toLowerCase(), formatEnum(budget.getType()), amount(budget.getAmount()), usage(budget.getUsed()));
        }
        table.print();

        out.println(ansi(String.format("%n  @|bold Budgets reset on:|@ %s%n", formatDate(check.getResetsAt()))));
    }
}
