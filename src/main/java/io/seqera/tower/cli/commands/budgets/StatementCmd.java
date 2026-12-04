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
import io.seqera.tower.cli.responses.budgets.BudgetStatement;
import picocli.CommandLine.Command;
import picocli.CommandLine.Mixin;
import picocli.CommandLine.Option;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

@Command(
        name = "statement",
        description = "Print the budget statement of an organization or a workspace for a month, as CSV with both budget types"
)
public class StatementCmd extends AbstractBudgetsCmd {

    @Mixin
    public BudgetScopeOptions scope;

    @Option(names = {"--month"}, description = MONTH_DESCRIPTION)
    public String month;

    @Override
    protected Response exec() throws ApiException, IOException {
        String yearMonth = month(month);
        BudgetTarget target = target(scope);

        File statement = target.isOrganization()
                ? budgetsApi().downloadBudgetStatement(target.orgId(), yearMonth)
                : budgetsApi().downloadWorkspaceBudgetStatement(target.orgId(), target.workspaceId(), yearMonth);

        try {
            return new BudgetStatement(Files.readString(statement.toPath()));
        } finally {
            Files.deleteIfExists(statement.toPath());
        }
    }
}
