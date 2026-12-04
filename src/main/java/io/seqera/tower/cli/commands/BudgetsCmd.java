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

package io.seqera.tower.cli.commands;

import io.seqera.tower.cli.commands.budgets.ChangesCmd;
import io.seqera.tower.cli.commands.budgets.CheckCmd;
import io.seqera.tower.cli.commands.budgets.DeleteCmd;
import io.seqera.tower.cli.commands.budgets.ListCmd;
import io.seqera.tower.cli.commands.budgets.SetCmd;
import io.seqera.tower.cli.commands.budgets.StatementCmd;
import picocli.CommandLine;

@CommandLine.Command(
        name = "budgets",
        description = "Manage the monthly CPU-hour and token budgets of organizations, workspaces, members and agents",
        subcommands = {
                ListCmd.class,
                SetCmd.class,
                DeleteCmd.class,
                ChangesCmd.class,
                StatementCmd.class,
                CheckCmd.class,
        }
)
public class BudgetsCmd extends AbstractRootCmd {
}
