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

package io.seqera.tower.cli.responses.participants;

import io.seqera.tower.cli.responses.Response;
import io.seqera.tower.model.MemberBudgetError;
import io.seqera.tower.model.ParticipantResponseDto;
import io.seqera.tower.model.ParticipantType;
import picocli.CommandLine;

import java.util.List;
import java.util.Objects;

import static io.seqera.tower.cli.utils.FormatHelper.formatEnum;
import static io.seqera.tower.cli.utils.FormatHelper.formatUntrusted;

public class ParticipantAdded extends Response {

    final public ParticipantResponseDto participant;
    final public String workspaceName;
    final public List<MemberBudgetError> budgetErrors;

    public ParticipantAdded(ParticipantResponseDto participant, String workspaceName, List<MemberBudgetError> budgetErrors) {
        this.participant = participant;
        this.workspaceName = workspaceName;
        this.budgetErrors = Objects.requireNonNullElse(budgetErrors, List.of());
    }

    @Override
    public String toString() {

        if (participant.getType() == ParticipantType.TEAM) {
            return ansi(String.format("%n  @|yellow Team '%s' was added as participant to '%s' workspace with role '%s'|@%n", participant.getTeamName(), workspaceName, participant.getWspRole()));
        }

        StringBuilder message = new StringBuilder(ansi(String.format("%n  @|yellow User '%s' was added as participant to '%s' workspace with role '%s'|@%n", participant.getUserName(), workspaceName, participant.getWspRole())));
        // Platform adds the participant even when a budget cannot be set. Its message stays out of the markup, which
        // a "|@" in it would end.
        for (MemberBudgetError error : budgetErrors) {
            message.append(ansi(String.format("  @|red %s budget was not set:|@ ", formatEnum(error.getType()))))
                    .append(formatUntrusted(error.getMessage()))
                    .append(System.lineSeparator());
        }
        return message.toString();
    }

    // The participant was added, but a script must not carry on as if every budget was set
    @Override
    public int getExitCode() {
        return budgetErrors.isEmpty() ? CommandLine.ExitCode.OK : CommandLine.ExitCode.SOFTWARE;
    }

}
