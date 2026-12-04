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

import io.seqera.tower.cli.responses.Response;
import io.seqera.tower.model.BudgetType;
import io.seqera.tower.model.UpdateBudgetResponse;

import static io.seqera.tower.cli.responses.budgets.BudgetFormat.amount;
import static io.seqera.tower.cli.responses.budgets.BudgetFormat.unit;

public class BudgetSet extends Response {

    public final String target;
    public final BudgetType type;
    public final UpdateBudgetResponse budget;

    public BudgetSet(String target, BudgetType type, UpdateBudgetResponse budget) {
        this.target = target;
        this.type = type;
        this.budget = budget;
    }

    @Override
    public String toString() {
        return ansi(String.format("%n  @|yellow %s budget of %s set to %s %s|@%n", type, target, amount(budget.getAmount()), unit(type)));
    }
}
