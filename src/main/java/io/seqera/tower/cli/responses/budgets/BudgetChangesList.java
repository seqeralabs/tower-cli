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

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.seqera.tower.cli.responses.Response;
import io.seqera.tower.cli.utils.PaginationInfo;
import io.seqera.tower.cli.utils.TableList;
import io.seqera.tower.model.ListBudgetChangesResponseBudgetChange;
import jakarta.annotation.Nullable;

import java.io.PrintWriter;
import java.util.List;
import java.util.Objects;

import static io.seqera.tower.cli.responses.budgets.BudgetFormat.TABLE_PREFIX;
import static io.seqera.tower.cli.responses.budgets.BudgetFormat.amount;
import static io.seqera.tower.cli.responses.budgets.BudgetFormat.holderKind;
import static io.seqera.tower.cli.utils.FormatHelper.formatDate;
import static io.seqera.tower.cli.utils.FormatHelper.formatDescription;
import static io.seqera.tower.cli.utils.FormatHelper.formatEnum;
import static io.seqera.tower.cli.utils.FormatHelper.formatUntrusted;

public class BudgetChangesList extends Response {

    // A reason can take 1000 characters, and the table pads every row to its longest cell: JSON output has it in full
    private static final int REASON_MAX_LENGTH = 60;

    public final String target;
    public final List<ListBudgetChangesResponseBudgetChange> changes;
    public final Long totalSize;

    @JsonIgnore
    @Nullable
    private final PaginationInfo paginationInfo;

    public BudgetChangesList(String target, List<ListBudgetChangesResponseBudgetChange> changes, @Nullable PaginationInfo paginationInfo) {
        this.target = target;
        this.changes = Objects.requireNonNullElse(changes, List.of());
        this.paginationInfo = paginationInfo;
        this.totalSize = paginationInfo == null ? null : paginationInfo.getTotalSize();
    }

    @Override
    public void toString(PrintWriter out) {
        out.println(ansi(String.format("%n  @|bold Budget changes of %s:|@%n", target)));

        if (changes.isEmpty()) {
            out.println(ansi("    @|yellow No budget changes found|@"));
            return;
        }

        // Keep the API order, newest first
        TableList table = new TableList(out, 8, "Date", "Action", "Type", "Budget of", "Previous", "New", "Changed by", "Reason");
        table.setPrefix(TABLE_PREFIX);
        for (ListBudgetChangesResponseBudgetChange change : changes) {
            table.addRow(formatDate(change.getCreatedAt()), Objects.toString(change.getAction(), ""), formatEnum(change.getType()),
                    budgetOf(change), amount(change.getPreviousAmount()), amount(change.getNewAmount()),
                    changedBy(change), reason(change));
        }
        table.print();

        PaginationInfo.addFooter(out, paginationInfo);
        out.println("");
    }

    private static String budgetOf(ListBudgetChangesResponseBudgetChange change) {
        if (change.getHolderId() != null) {
            String holderName = Objects.requireNonNullElse(change.getHolderName(), change.getHolderId());
            return String.format("%s %s", holderKind(change.getHolderType()), formatUntrusted(holderName));
        }
        if (change.getWorkspaceId() != null) {
            String workspaceName = Objects.requireNonNullElse(change.getWorkspaceName(), change.getWorkspaceId().toString());
            return String.format("workspace %s", formatUntrusted(workspaceName));
        }
        return "organization";
    }

    private static String reason(ListBudgetChangesResponseBudgetChange change) {
        if (change.getReason() == null) {
            return "";
        }
        return formatUntrusted(formatDescription(change.getReason(), REASON_MAX_LENGTH));
    }

    // The user name is null once the user no longer exists
    private static String changedBy(ListBudgetChangesResponseBudgetChange change) {
        if (change.getActorUserName() != null) {
            return formatUntrusted(change.getActorUserName());
        }
        return String.format("user %s", change.getActorUserId());
    }
}
