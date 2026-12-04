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


package io.seqera.tower.cli.commands.agents;

import io.seqera.tower.ApiException;
import io.seqera.tower.cli.commands.global.WorkspaceRequiredOptions;
import io.seqera.tower.cli.responses.Response;
import io.seqera.tower.cli.responses.agents.AgentLaunched;
import io.seqera.tower.model.AgentDbDto;
import io.seqera.tower.model.LaunchAgentRequest;
import io.seqera.tower.model.LaunchAgentResponse;
import picocli.CommandLine.ArgGroup;
import picocli.CommandLine.Command;
import picocli.CommandLine.Mixin;

import java.io.IOException;

@Command(
        name = "launch",
        description = "Launch a background run of a configured agent (--id or --name). The run acts as the agent's service account. Given instructions override the agent's own for this run."
)
public class LaunchCmd extends AbstractAgentsCmd {

    @Mixin
    public WorkspaceRequiredOptions workspace;

    @Mixin
    public AgentRefOptions ref;

    @ArgGroup
    public AgentInstructionsOptions instructions;

    @Override
    protected Response exec() throws ApiException, IOException {
        Long wspId = workspaceId(workspace.workspace);
        AgentDbDto agent = fetchAgent(ref.agent, wspId);
        LaunchAgentRequest request = new LaunchAgentRequest()
                .agentConfigId(agent.getId())
                .instructions(instructions != null ? instructions.read() : agent.getAgentInstructions());

        LaunchAgentResponse response = agentsApi().launchAgent(request, wspId);
        return new AgentLaunched(workspaceRef(wspId), response.getAgentRunId(), response.getStatus());
    }
}
