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

package io.seqera.tower.cli.commands.credentials.update;

import io.seqera.tower.ApiException;
import io.seqera.tower.cli.commands.credentials.providers.CredentialsProvider;
import io.seqera.tower.cli.commands.credentials.providers.TwAgentProvider;
import io.seqera.tower.cli.responses.Response;
import io.seqera.tower.model.AgentSecurityKeys;
import io.seqera.tower.model.Credentials;
import io.seqera.tower.model.SecurityKeys;
import picocli.CommandLine.Command;
import picocli.CommandLine.Mixin;

import java.io.IOException;

@Command(
        name = "agent",
        description = "Update new Tower Agent credentials"
)
public class UpdateAgentCmd extends AbstractUpdateCmd {

    @Mixin
    protected TwAgentProvider provider;

    @Override
    protected CredentialsProvider getProvider() {
        return provider;
    }

    @Override
    protected Response update(Credentials creds, Long wspId) throws ApiException, IOException {
        // Platform replaces the stored keys as a whole: default to the sharing of the existing credentials
        if (!provider.hasShared()) {
            SecurityKeys keys = storedKeys(creds, wspId);
            provider.inheritShared(keys instanceof AgentSecurityKeys agent ? agent.getShared() : null);
        }
        return super.update(creds, wspId);
    }
}
