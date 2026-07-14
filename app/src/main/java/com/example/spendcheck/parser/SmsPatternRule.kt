package com.example.spendcheck.parser

import com.example.spendcheck.data.TransactionType

/**
 * A single "rule" for recognizing one SMS phrasing and pulling a transaction out of it.
 *
 * The whole parser module is built around a LIST of these rules (see [SmsPatternRules])
 * rather than one giant regex. That's the key design choice that makes "add more SMS
 * formats later" easy: to support a new bank's wording, you add one new SmsPatternRule to
 * the list - you never need to touch [SmsParser] or any other rule.
 */
data class SmsPatternRule(
    // A short human-readable name, purely for debugging/logging (e.g. "HDFC Debit").
    val name: String,

    // The regex tried against the SMS body. Must be written with capture groups named
    // (?<amount>...) and (?<counterparty>...) so SmsParser can pull values out generically.
    val pattern: Regex,

    // Whether a match against this pattern means money went out (DEBIT) or came in (CREDIT).
    val type: TransactionType
)

/**
 * SmsPatternRules.all is the master list of recognized SMS formats.
 *
 * Each pattern below is deliberately kept readable with Kotlin's raw-string ("""...""")
 * syntax and RegexOption.IGNORE_CASE, so you can eyeball what each one is matching.
 * They cover common Indian bank/UPI wording as a starting point - real messages vary a lot
 * bank to bank, so expect to add more rules here as you see real SMS text that doesn't
 * get caught.
 *
 * Capture groups used:
 *   amount        - the numeric transaction amount (may include commas/decimals)
 *   counterparty  - who the money went to/came from (merchant, UPI handle, bank ref)
 */
object SmsPatternRules {

    val all: List<SmsPatternRule> = listOf(
        // Example: "Rs.500.00 debited from a/c XX1234 on 05-07-26 to VPA merchant@okhdfc UPI Ref 123456789"
        SmsPatternRule(
            name = "Generic UPI Debit",
            pattern = Regex(
                """(?:rs\.?|inr)\s?(?<amount>[\d,]+(?:\.\d{1,2})?)\s?(?:is\s)?debited.*?(?:to|at|towards)\s+(?:vpa\s+)?(?<counterparty>[a-zA-Z0-9@._\-\s]+?)(?:\s+(?:upi|ref|on|\.|$))""",
                RegexOption.IGNORE_CASE
            ),
            type = TransactionType.DEBIT
        ),

        // Example: "Rs.1500.00 credited to a/c XX1234 on 05-07-26 from VPA sender@okaxis UPI Ref 987654321"
        SmsPatternRule(
            name = "Generic UPI Credit",
            pattern = Regex(
                """(?:rs\.?|inr)\s?(?<amount>[\d,]+(?:\.\d{1,2})?)\s?(?:is\s)?credited.*?(?:from|by)\s+(?:vpa\s+)?(?<counterparty>[a-zA-Z0-9@._\-\s]+?)(?:\s+(?:upi|ref|on|\.|$))""",
                RegexOption.IGNORE_CASE
            ),
            type = TransactionType.CREDIT
        ),

        // Example: "Your a/c XX1234 has been debited with Rs.2,000.00 on 05-Jul-26 towards AMAZON PAY"
        SmsPatternRule(
            name = "Bank Account Debit",
            pattern = Regex(
                """debited\s+with\s+(?:rs\.?|inr)\s?(?<amount>[\d,]+(?:\.\d{1,2})?).*?(?:towards|at|for)\s+(?<counterparty>[a-zA-Z0-9@._\-\s]+?)(?:\s+on\s|$)""",
                RegexOption.IGNORE_CASE
            ),
            type = TransactionType.DEBIT
        ),

        // Example: "Your a/c XX1234 has been credited with Rs.50,000.00 on 01-Jul-26 by SALARY-ACME CORP"
        SmsPatternRule(
            name = "Bank Account Credit",
            pattern = Regex(
                """credited\s+with\s+(?:rs\.?|inr)\s?(?<amount>[\d,]+(?:\.\d{1,2})?).*?(?:by|from)\s+(?<counterparty>[a-zA-Z0-9@._\-\s]+?)(?:\s+on\s|$)""",
                RegexOption.IGNORE_CASE
            ),
            type = TransactionType.CREDIT
        ),

        // Example: "Sent Rs.300.00 from your account to merchant@ybl on 05-07-26 UPI Ref no 123456789012"
        SmsPatternRule(
            name = "UPI Sent",
            pattern = Regex(
                """sent\s+(?:rs\.?|inr)\s?(?<amount>[\d,]+(?:\.\d{1,2})?).*?\bto\s+(?<counterparty>[a-zA-Z0-9@._\-\s]+?)(?:\s+on\s|\s+upi|$)""",
                RegexOption.IGNORE_CASE
            ),
            type = TransactionType.DEBIT
        ),

        // Example: "You have received Rs.750.00 from john@oksbi via UPI on 05-07-26"
        SmsPatternRule(
            name = "UPI Received",
            pattern = Regex(
                """received\s+(?:rs\.?|inr)\s?(?<amount>[\d,]+(?:\.\d{1,2})?).*?\bfrom\s+(?<counterparty>[a-zA-Z0-9@._\-\s]+?)(?:\s+on\s|\s+via|$)""",
                RegexOption.IGNORE_CASE
            ),
            type = TransactionType.CREDIT
        ),

        // Example: "Spent Rs.899 on your HDFC Credit Card at AMAZON on 05-07-26"
        SmsPatternRule(
            name = "Credit Card Spend",
            pattern = Regex(
                """spent\s+(?:rs\.?|inr)\s?(?<amount>[\d,]+(?:\.\d{1,2})?).*?\bat\s+(?<counterparty>[a-zA-Z0-9@._\-\s]+?)(?:\s+on\s|$)""",
                RegexOption.IGNORE_CASE
            ),
            type = TransactionType.DEBIT
        ),

        // Example: "INR 649.00 spent using ICICI Bank Card XX2019 on 10-Jul-26 on NETFLIX.
        // Avl Limit: INR 2,98,128.32." - note the amount comes BEFORE "spent" here, unlike
        // the "Credit Card Spend" rule above, and the merchant follows a second "on" (the
        // first "on" introduces the transaction date).
        SmsPatternRule(
            name = "Credit Card Spend (Amount First)",
            pattern = Regex(
                """(?:rs\.?|inr)\s?(?<amount>[\d,]+(?:\.\d{1,2})?)\s+spent\s+using\s+.*?card\s+\S+\s+on\s+\S+\s+on\s+(?<counterparty>[a-zA-Z0-9@._\-\s]+?)(?:\.|$)""",
                RegexOption.IGNORE_CASE
            ),
            type = TransactionType.DEBIT
        )
    )
}
