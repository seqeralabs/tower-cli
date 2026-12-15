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

package io.seqera.tower.cli.commands.credentials.providers;

import io.seqera.tower.model.AgentSecurityKeys;
import io.seqera.tower.model.Credentials.ProviderEnum;
import picocli.CommandLine.Option;

import java.io.IOException;

public class TwAgentProvider extends AbstractProvider<AgentSecurityKeys> {

    @Option(names = {"--connection-id"}, description = "Seqera Platform Agent connection identifier. Unique identifier for the agent connection used to execute workflows.", required = true)
    public String connectionId;

    @Option(names = {"--work-dir"}, description = "Default work directory path for workflow execution on the agent. Must be accessible to the agent process. Default: $TW_AGENT_WORK.", defaultValue = "$TW_AGENT_WORK")
    public String workDir;

    @Option(names = {"--shared"}, negatable = true, description = "Share these credentials with all workspace users. Their pipelines then run through the credentials owner's Tower Agent connection, and so as the owner's user on the cluster. Use --no-shared to stop sharing. On update, it defaults to the sharing of the existing credentials.")
    public Boolean shared;

    // Sharing of the existing credentials, used on update when '--[no-]shared' is not given
    private Boolean inheritedShared;

    public TwAgentProvider() {
        super(ProviderEnum.TW_AGENT);
    }

    @Override
    public AgentSecurityKeys securityKeys() throws IOException {
        return new AgentSecurityKeys()
                .connectionId(connectionId)
                .workDir(workDir)
                .shared(getShared());
    }

    public boolean hasShared() {
        return shared != null;
    }

    public void inheritShared(Boolean shared) {
        this.inheritedShared = shared;
    }

    private Boolean getShared() {
        if (shared == null) {
            return inheritedShared;
        }
        return shared;
    }
}
