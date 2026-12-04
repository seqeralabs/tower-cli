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
import io.seqera.tower.model.ListWorkspaceBudgetsResponse;
import io.seqera.tower.model.ListWorkspaceBudgetsResponseHolderBudgets;
import io.seqera.tower.model.ListWorkspaceBudgetsResponseHoldersUsage;

import java.io.PrintWriter;
import java.util.List;
import java.util.Objects;

import static io.seqera.tower.cli.responses.budgets.BudgetFormat.TABLE_PREFIX;
import static io.seqera.tower.cli.responses.budgets.BudgetFormat.amount;
import static io.seqera.tower.cli.responses.budgets.BudgetFormat.exceeded;
import static io.seqera.tower.cli.responses.budgets.BudgetFormat.holderKind;
import static io.seqera.tower.cli.responses.budgets.BudgetFormat.usage;
import static io.seqera.tower.cli.utils.FormatHelper.formatDate;
import static io.seqera.tower.cli.utils.FormatHelper.formatEnum;
import static io.seqera.tower.cli.utils.FormatHelper.formatUntrusted;

public class WorkspaceBudgetsList extends Response {

    public final String workspaceRef;
    public final ListWorkspaceBudgetsResponse budgets;

    public WorkspaceBudgetsList(String workspaceRef, ListWorkspaceBudgetsResponse budgets) {
        this.workspaceRef = workspaceRef;
        this.budgets = budgets;
    }

    @Override
    public void toString(PrintWriter out) {
        out.println(ansi(String.format("%n  @|bold Budgets of workspace %s from %s to %s:|@%n",
                workspaceRef, formatDate(budgets.getPeriodStart()), formatDate(budgets.getPeriodEnd()))));
        BudgetFormat.printBudgets(out, Objects.requireNonNullElse(budgets.getWorkspace(), List.of()));

        printHoldersUsage(out, Objects.requireNonNullElse(budgets.getHoldersUsage(), List.of()));

        out.println(ansi(String.format("%n  @|bold Member and agent budgets:|@%n")));
        List<ListWorkspaceBudgetsResponseHolderBudgets> holders = Objects.requireNonNullElse(budgets.getHolders(), List.of());
        if (holders.isEmpty()) {
            out.println(ansi("    @|yellow No member or agent with a budget or usage|@"));
            out.println("");
            return;
        }

        TableList table = new TableList(out, 8, "Holder", "ID", "Name", "Type", "Amount", "Used", "Remaining", "Exceeded");
        table.setPrefix(TABLE_PREFIX);
        for (ListWorkspaceBudgetsResponseHolderBudgets holder : holders) {
            for (BudgetAndUsage budget : Objects.requireNonNullElse(holder.getBudgets(), List.<BudgetAndUsage>of())) {
                table.addRow(holderKind(holder.getHolderType()), Objects.toString(holder.getHolderId(), ""), formatUntrusted(holder.getName()),
                        formatEnum(budget.getType()), amount(budget.getAmount()), usage(budget.getUsed()),
                        usage(budget.getRemaining()), exceeded(budget.getExceeded()));
            }
        }
        table.print();
        out.println("");
    }

    private void printHoldersUsage(PrintWriter out, List<ListWorkspaceBudgetsResponseHoldersUsage> holdersUsage) {
        if (holdersUsage.isEmpty()) {
            return;
        }
        out.println(ansi(String.format("%n  @|bold Usage by members and agents:|@%n")));
        TableList table = new TableList(out, 3, "Type", "Members", "Agents");
        table.setPrefix(TABLE_PREFIX);
        for (ListWorkspaceBudgetsResponseHoldersUsage typeUsage : holdersUsage) {
            table.addRow(formatEnum(typeUsage.getType()), usage(typeUsage.getMembers()), usage(typeUsage.getAgents()));
        }
        table.print();
    }
}
