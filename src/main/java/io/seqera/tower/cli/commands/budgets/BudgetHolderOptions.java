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

import picocli.CommandLine.ArgGroup;
import picocli.CommandLine.Option;

/** Selects a member or agent of the workspace, whose own budget a command writes instead of the workspace's. */
public class BudgetHolderOptions {

    @ArgGroup(heading = "%nMember or agent budget, instead of the workspace budget (optional, at most one):%n")
    public Holder holder;

    public static class Holder {

        @Option(names = {"--member"}, description = "Username or email of a user with access to the workspace, for their member budget. Looking it up needs the organization owner role: workspace owners and admins give --member-id instead.")
        public String member;

        @Option(names = {"--member-id"}, description = "User ID of a user with access to the workspace, for their member budget, as the ID column of 'tw budgets list' shows it.")
        public Long memberId;

        @Option(names = {"--agent"}, description = "Name of an agent of the workspace, for its budget.")
        public String agent;

        @Option(names = {"--agent-id"}, description = "Identifier of an agent of the workspace, for its budget.")
        public String agentId;
    }
}
