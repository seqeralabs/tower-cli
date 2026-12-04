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
import io.seqera.tower.cli.commands.AbstractApiCmd;
import io.seqera.tower.cli.exceptions.TowerException;
import io.seqera.tower.model.AgentDbDto;
import io.seqera.tower.model.ServiceAccountDto;
import picocli.CommandLine.Command;

@Command
public abstract class AbstractAgentsCmd extends AbstractApiCmd {

    protected AgentDbDto fetchAgent(AgentRefOptions.AgentRef ref, Long wspId) throws ApiException {
        String agentId = ref.id != null ? ref.id : findAgentByName(ref.name, wspId).getId();
        return agentsApi().describeAgent(agentId, wspId).getAgent();
    }

    protected Long serviceAccountId(AgentServiceAccountOptions serviceAccount, Long wspId) throws ApiException {
        if (serviceAccount == null) {
            return null;
        }
        if (serviceAccount.id != null) {
            return serviceAccount.id;
        }
        ServiceAccountDto sa = findServiceAccountByName(orgId(wspId), serviceAccount.name);
        if (sa == null) {
            throw new TowerException(String.format("Service account '%s' not found in organization '%s'", serviceAccount.name, orgName(wspId)));
        }
        return sa.getId();
    }
}
