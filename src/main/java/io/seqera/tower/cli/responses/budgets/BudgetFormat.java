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

import io.seqera.tower.cli.utils.TableList;
import io.seqera.tower.model.BudgetAndUsage;
import io.seqera.tower.model.BudgetHolderType;
import io.seqera.tower.model.BudgetType;

import java.io.PrintWriter;
import java.math.BigDecimal;
import java.math.RoundingMode;

import static io.seqera.tower.cli.utils.FormatHelper.formatDate;
import static io.seqera.tower.cli.utils.FormatHelper.formatEnum;

/** Formats budget amounts and usage the same way in every budget response. */
final class BudgetFormat {

    static final String TABLE_PREFIX = "    ";

    // CPU hours are fractional; two decimals match the Budgets page
    private static final int USAGE_DECIMALS = 2;

    private BudgetFormat() {
    }

    /** "-" for a type without a budget: Platform lists its usage alone. */
    static String amount(Long amount) {
        return amount == null ? "-" : amount.toString();
    }

    static String usage(BigDecimal value) {
        if (value == null) {
            return "-";
        }
        return value.setScale(USAGE_DECIMALS, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    static String exceeded(Boolean exceeded) {
        return Boolean.TRUE.equals(exceeded) ? "yes" : "no";
    }

    static String unit(BudgetType type) {
        if (type == BudgetType.CPU_HOURS) {
            return "CPU hours";
        }
        if (type == BudgetType.TOKENS) {
            return "tokens";
        }
        return "units";
    }

    static String holderKind(BudgetHolderType type) {
        if (type == BudgetHolderType.USER) {
            return "member";
        }
        if (type == BudgetHolderType.AGENT) {
            return "agent";
        }
        return "holder";
    }

    static void printBudgets(PrintWriter out, Iterable<BudgetAndUsage> budgets) {
        TableList table = new TableList(out, 6, "Type", "Amount", "Used", "Remaining", "Exceeded", "Updated");
        table.setPrefix(TABLE_PREFIX);
        for (BudgetAndUsage budget : budgets) {
            table.addRow(formatEnum(budget.getType()), amount(budget.getAmount()), usage(budget.getUsed()),
                    usage(budget.getRemaining()), exceeded(budget.getExceeded()), formatDate(budget.getUpdatedAt()));
        }
        table.print();
    }
}
