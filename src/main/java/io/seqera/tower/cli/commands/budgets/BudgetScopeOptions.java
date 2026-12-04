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

import io.seqera.tower.cli.commands.global.WorkspaceOptionalOptions;
import picocli.CommandLine.Option;

/**
 * Selects the organization or the workspace whose budgets a command reads or writes. The workspace defaults to
 * TOWER_WORKSPACE_ID like everywhere else, so an explicit organization takes precedence over that default;
 * AbstractBudgetsCmd refuses both options given on the command line.
 */
public class BudgetScopeOptions {

    @Option(names = {"-o", "--organization"}, description = "Organization name or numeric ID, for the budgets of the organization. Specify either the organization or the workspace.")
    public String organization;

    @Option(names = {"-w", "--workspace"}, description = "Workspace numeric identifier or reference in OrganizationName/WorkspaceName format, for the budgets of the workspace (defaults to TOWER_WORKSPACE_ID environment variable).", defaultValue = WorkspaceOptionalOptions.DEFAULT_VALUE)
    public String workspace;
}
